import { randomBytes, randomUUID } from 'node:crypto'
import { expect as playwrightExpect, test } from '@playwright/test'
import process from 'node:process'

const seedPassword = process.env.SKILLNEX_DEV_SEED_PASSWORD
if (!seedPassword) throw new Error('Real backend test seed password must come from the Playwright configuration')


const API_URL = 'http://127.0.0.1:8080'

// All real-browser contexts and direct fixture requests share localhost.
// Keep actual production rate limiting enabled. The conservative rolling
// budget leaves headroom below 60 API requests per 60-second server window.
// No request is mocked, retried on 429, or given a spoofed client address.
const WINDOW_MS = 61_000
const MAX_API_STARTS = 42
const ACTION_TIMEOUT_MS = 75_000
const pause = ms => new Promise(resolve => setTimeout(resolve, ms))
const expect = playwrightExpect.configure({ timeout: WINDOW_MS + 10_000 })
let starts = []
let queue = Promise.resolve()
let initialized = false
let rateFailures = []

function reserveApiSlot() {
  const next = queue.then(async () => {
    for (;;) {
      const now = Date.now()
      starts = starts.filter(start => now - start < WINDOW_MS)
      if (starts.length < MAX_API_STARTS) { starts.push(now); return }
      await pause(Math.max(1, starts[0] + WINDOW_MS - now))
    }
  })
  queue = next.catch(() => {})
  return next
}

function recordRateFailure(response) {
  if (response.url().startsWith(API_URL + '/api/') && response.status() === 429) {
    rateFailures.push(new URL(response.url()).pathname)
  }
}

async function paceContext(context) {
  context.setDefaultTimeout(ACTION_TIMEOUT_MS)
  context.setDefaultNavigationTimeout(ACTION_TIMEOUT_MS)
  context.on('response', recordRateFailure)
  await context.route(API_URL + '/api/**', async route => {
    await reserveApiSlot()
    // A navigation or context teardown may cancel an earlier queued request.
    // Do not fail the next test for that expected disposal.
    try { await route.continue() }
    catch (error) {
      if (!/closed|disposed|interception.*invalid/i.test(error.message)) throw error
    }
  })
}

async function apiCall(request, method, url, options) {
  await reserveApiSlot()
  const response = await request[method](url, options)
  recordRateFailure(response)
  return response
}

// Keep the shared budget within one worker. If Playwright starts a fresh
// worker following a failure/retry, the previous server window still exists.
test.describe.configure({ mode: 'default' })
test.beforeEach(async ({ context }, testInfo) => {
  testInfo.setTimeout(300_000)
  if (!initialized) {
    initialized = true
    if (testInfo.workerIndex > 0) await pause(WINDOW_MS)
  }
  rateFailures = []
  await paceContext(context)
})
test.afterEach(() => expect(rateFailures, 'Real backend returned HTTP 429').toEqual([]))

async function registerLearner(request, fullName = 'Playwright E2E Student') {
  const credentials = {
    email: `playwright-${randomUUID()}@example.test`,
    password: randomBytes(18).toString('base64url'),
    fullName,
    role: 'student',
    ageConfirmed: true,
  }
  const registration = await apiCall(request, 'post', API_URL + '/api/auth/register', { data: credentials })
  expect(registration.status()).toBe(201)
  return { credentials, learner: await registration.json() }
}

async function sessionFor(request, credentials) {
  const response = await apiCall(request, 'post', API_URL + '/api/auth/login', { data: credentials })
  expect(response.status()).toBe(200)
  const session = await response.json()
  return { session, headers: { Authorization: `Bearer ${session.token}` } }
}

async function seedAdmin(request) {
  return sessionFor(request, { email: 'admin@skillnex.com', password: seedPassword })
}

async function enrollLearner(request, headers, learner, classId) {
  const enrollment = await apiCall(request, 'post', API_URL + '/api/classes/enroll', {
    headers, data: { studentId: learner.id, classId },
  })
  expect(enrollment.status()).toBe(201)
}

async function chooseOption(select, value) {
  // Assert the exact accessible native select and the expected authorized
  // option before selecting; avoid an opaque action wait on a missing label.
  await expect(select).toBeVisible()
  await expect(select).toBeEnabled()
  await expect(select.locator(`option[value="${value}"]`)).toHaveCount(1)
  await select.selectOption(String(value), { timeout: ACTION_TIMEOUT_MS })
  await expect(select).toHaveValue(String(value))
}

async function browserSignIn(page, credentials) {
  await page.goto('/login')
  await page.getByLabel('Email').fill(credentials.email)
  await page.getByLabel('Password', { exact: true }).fill(credentials.password)
  await page.getByRole('button', { name: 'Sign In' }).click()
  await expect(page).not.toHaveURL(/\/login(?:\?.*)?$/)
}

test('student logs in, completes a seeded exam, and reloads the saved result', async ({ page, request }) => {
  const { credentials, learner } = await registerLearner(request)

  // Provision actual enrollment as the dev-only fixture admin.
  const { headers } = await seedAdmin(request)
  const classes = await apiCall(request, 'get', API_URL + '/api/classes', { headers })
  expect(classes.status()).toBe(200)
  const schoolClass = (await classes.json()).find(item => item.name === 'Class 10 - A')
  expect(schoolClass).toBeTruthy()
  await enrollLearner(request, headers, learner, schoolClass.id)

  await browserSignIn(page, credentials)
  await page.getByRole('navigation').getByRole('link', { name: 'Exams', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Examinations' })).toBeVisible()
  await page.getByRole('button', { name: 'Start Exam' }).first().click()

  await expect(page.locator('.question-text')).toBeVisible()
  const questionCount = await page.locator('.palette-btn').count()
  expect(questionCount).toBeGreaterThan(0)
  for (let question = 0; question < questionCount; question++) {
    await page.locator('.options-list .option-btn').first().click()
    if (question < questionCount - 1) {
      await page.getByRole('button', { name: 'Next' }).click()
    }
  }
  await page.getByRole('button', { name: 'Submit Exam' }).click()

  await expect(page).toHaveURL(/\/exams\/result\/\d+$/)
  await expect(page.getByRole('heading', { name: 'Well Done!' })).toBeVisible()
  await expect(page.getByText('100.0%', { exact: true })).toBeVisible()

  await expect(page.getByRole('heading', { name: 'Answer Review' })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('heading', { name: 'Well Done!' })).toBeVisible()
  await expect(page.getByText('100.0%', { exact: true })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Answer Review' })).toBeVisible()
})


test('teacher sees assigned classes and analytics and publishes a reviewed draft', async ({ page, request }) => {
  const credentials = { email: 'amit.teacher@skillnex.com', password: seedPassword }
  const { session, headers } = await sessionFor(request, credentials)
  const subjectsResponse = await apiCall(request, 'get', 'http://127.0.0.1:8080/api/subjects', { headers })
  expect(subjectsResponse.status()).toBe(200)
  const subject = (await subjectsResponse.json()).find(item => item.teacherId === session.id)
  expect(subject).toBeTruthy()
  const title = `Teacher review ${randomUUID()}`
  const draftResponse = await apiCall(request, 'post', 'http://127.0.0.1:8080/api/exams', {
    headers, data: { subjectId: subject.id, title, scheduledAt: '2090-01-01T00:00:00',
      durationMinutes: 15, publish: false, questions: [{ questionText: 'Which is first?', optionA: 'One', optionB: 'Two',
        correctOption: 'A', marks: 2 }] },
  })
  expect(draftResponse.status()).toBe(201)
  const draft = await draftResponse.json()
  expect(draft.status).toBe('draft')
  await browserSignIn(page, credentials)
  await page.getByRole('link', { name: 'My Classes & Rosters' }).click()
  await expect(page.getByRole('heading', { name: 'Assigned classes' })).toBeVisible()
  await expect(page.getByText('Class 10 - A', { exact: true }).first()).toBeVisible()
  await page.getByRole('link', { name: 'Student Analytics' }).click()
  await expect(page.getByRole('heading', { name: 'Student analytics' })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Recent closed attempts' })).toBeVisible()
  await page.goto('/exams')
  await expect(page.getByText(title, { exact: true })).toBeVisible()
  const card = page.locator('.card').filter({ hasText: title })
  await card.getByRole('button', { name: 'Edit / publish' }).click()
  await expect(page.getByLabel('Title *')).toHaveValue(title)
  await expect(page.getByLabel('Question 1, correct option')).toHaveValue('A')
  await page.getByRole('button', { name: 'Publish exam' }).click()
  await expect(page).toHaveURL(/\/exams$/)
  const publishedResponse = await apiCall(request, 'get', `http://127.0.0.1:8080/api/exams/${draft.id}`, { headers })
  expect(publishedResponse.status()).toBe(200)
  expect((await publishedResponse.json()).status).toBe('scheduled')
})


test('teacher shares approved class material, homework and announcements only with enrolled learners', async ({ page, browser, request, baseURL }) => {
  // The existing dev fixture supplies a teacher and assigned class. Only the
  // two randomized test learners and synthetic academic records are created.
  // The three real role workflows may span several actual 60-second
  // rate-limit windows. Every action is independently bounded at 75s.
  test.setTimeout(420_000)
  const teacherCredentials = { email: 'amit.teacher@skillnex.com', password: seedPassword }
  const { session: teacher, headers: teacherHeaders } = await sessionFor(request, teacherCredentials)
  const { headers: adminHeaders } = await seedAdmin(request)
  const subjectsResponse = await apiCall(request, 'get', API_URL + '/api/subjects', { headers: teacherHeaders })
  expect(subjectsResponse.status()).toBe(200)
  const subject = (await subjectsResponse.json()).find(item => item.teacherId === teacher.id && item.classId != null)
  expect(subject).toBeTruthy()
  const run = randomUUID()
  const enrolled = await registerLearner(request, `E2E enrolled ${run}`)
  const outside = await registerLearner(request, `E2E outside ${run}`)
  await enrollLearner(request, adminHeaders, enrolled.learner, subject.classId)

  // Isolated browser contexts ensure no JWT/session crosses actor boundaries.
  const studentContext = await browser.newContext({ baseURL })
  const outsideContext = await browser.newContext({ baseURL })
  await paceContext(studentContext)
  await paceContext(outsideContext)
  try {
    const studentPage = await studentContext.newPage()
    const outsidePage = await outsideContext.newPage()
    await browserSignIn(page, teacherCredentials)
    await browserSignIn(studentPage, enrolled.credentials)
    await browserSignIn(outsidePage, outside.credentials)

    await test.step('review and publish a private teacher note', async () => {
      const title = `Class material ${run}`
      const content = 'Synthetic original revision notes: an even integer can be written as two times an integer.'
      await page.goto('/subjects/' + subject.id)
      await page.getByLabel('Note title', { exact: true }).fill(title)
      await page.getByLabel('Note content', { exact: true }).fill(content)
      await page.getByRole('button', { name: 'Save private note' }).click()
      await expect(page.getByText(title, { exact: true })).toBeVisible()

      await page.goto('/teacher/materials')
      await expect(page.getByRole('heading', { name: 'Publish study materials' })).toBeVisible()
      const teacherCard = page.getByRole('article').filter({ has: page.getByRole('heading', { name: title, exact: true }) })
      await teacherCard.getByRole('button', { name: 'Review material' }).click()
      await expect(page.getByText(content, { exact: true })).toBeVisible()
      const publish = page.getByRole('button', { name: 'Publish reviewed material' })
      await expect(publish).toBeDisabled()

      // The draft is invisible to a genuinely enrolled learner before review.
      await studentPage.goto('/student/materials')
      await expect(studentPage.getByRole('heading', { name: 'Class study materials' })).toBeVisible()
      await expect(studentPage.getByText('Loading materials…', { exact: true })).toHaveCount(0)
      await expect(studentPage.getByText('Materials could not be loaded.')).toHaveCount(0)
      await expect(studentPage.getByRole('heading', { name: title, exact: true })).toHaveCount(0)

      await page.getByRole('checkbox').check()
      await publish.click()
      await expect(page.getByText('Published to enrolled students.')).toBeVisible()
      await studentPage.reload()
      const studentCard = studentPage.getByRole('article').filter({ has: studentPage.getByRole('heading', { name: title, exact: true }) })
      await studentCard.getByRole('button', { name: 'Read material' }).click()
      await expect(studentPage.getByText(content, { exact: true })).toBeVisible()

      // Outside learner has no enrolled class and cannot list or directly read the publication.
      await outsidePage.goto('/student/materials')
      await expect(outsidePage.getByRole('heading', { name: 'Class study materials' })).toBeVisible()
      await expect(outsidePage.getByText('No published materials on this page')).toBeVisible()
      const publicationList = await apiCall(request, 'get', API_URL + '/api/material-publications/teacher', { headers: teacherHeaders })
      expect(publicationList.status()).toBe(200)
      const publication = (await publicationList.json()).content.find(item => item.title === title)
      expect(publication).toBeTruthy()
      const { headers: outsideHeaders } = await sessionFor(request, outside.credentials)
      const denied = await apiCall(request, 'get', API_URL + '/api/material-publications/student/' + publication.materialId, { headers: outsideHeaders })
      expect(denied.status()).toBe(404)

      await page.getByRole('button', { name: 'Unpublish', exact: true }).click()
      await page.getByRole('button', { name: 'Confirm withdrawal' }).click()
      await expect(page.getByText('Publication withdrawn. Students cannot open it again.')).toBeVisible()
      await studentPage.reload()
      await expect(studentPage.getByText('Loading materials…', { exact: true })).toHaveCount(0)
      await expect(studentPage.getByText('Materials could not be loaded.')).toHaveCount(0)
      await expect(studentPage.getByRole('heading', { name: title, exact: true })).toHaveCount(0)
      await expect(studentPage.getByText(content, { exact: true })).toHaveCount(0)
      const { headers: enrolledHeaders } = await sessionFor(request, enrolled.credentials)
      const withdrawn = await apiCall(request, 'get', API_URL + '/api/material-publications/student/' + publication.materialId, { headers: enrolledHeaders })
      expect(withdrawn.status()).toBe(404)
      console.log('[real-e2e] material publication, enrollment boundary and withdrawal verified')
    })

    await test.step('publish homework, receive a response, and return private feedback', async () => {
      const title = `Homework ${run}`
      const answer = 'Twelve is even because it is two multiplied by six.'
      const feedback = 'Good use of the definition and a valid example.'
      await page.goto('/assignments')
      await expect(page.getByRole('heading', { name: 'Homework assignments' })).toBeVisible()
      await page.getByRole('button', { name: 'Create homework', exact: true }).click()
      await expect(page.getByRole('heading', { name: 'New homework draft', exact: true })).toBeVisible()
      await chooseOption(page.getByRole('combobox', { name: 'Class', exact: true }), subject.classId)
      await chooseOption(page.getByRole('combobox', { name: 'Subject', exact: true }), subject.id)
      await page.getByLabel('Title', { exact: true }).fill(title)
      await page.getByLabel('Instructions', { exact: true }).fill('Explain why twelve is an even integer.')
      const nextDay = new Date(Date.now() + 24 * 60 * 60 * 1000)
      const due = new Date(nextDay.getTime() - nextDay.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
      await page.getByLabel('Due date and time (local)', { exact: true }).fill(due)
      await page.getByLabel('Maximum marks', { exact: true }).fill('10')
      await page.getByRole('button', { name: 'Save draft' }).click()
      const teacherCard = page.getByRole('article').filter({ has: page.getByRole('heading', { name: title, exact: true }) })
      await expect(teacherCard.getByText('Draft', { exact: true })).toBeVisible()
      await studentPage.goto('/assignments')
      await expect(studentPage.getByRole('heading', { name: 'Homework', exact: true })).toBeVisible()
      await expect(studentPage.getByText('Loading homework…')).toHaveCount(0)
      await expect(studentPage.getByText('Could not load your homework assignments.')).toHaveCount(0)
      await expect(studentPage.getByRole('heading', { name: title, exact: true })).toHaveCount(0)
      await teacherCard.getByRole('button', { name: 'Publish homework' }).click()
      await expect(teacherCard.getByText('Published', { exact: true })).toBeVisible()
      console.log('[real-e2e] homework draft visibility and published state verified')

      await studentPage.reload()
      const studentCard = studentPage.getByRole('article').filter({ has: studentPage.getByRole('heading', { name: title, exact: true }) })
      await expect(studentCard.getByRole('heading', { name: title, exact: true })).toBeVisible()
      await studentCard.getByRole('textbox', { name: 'Your homework response', exact: true }).fill(answer)
      await studentCard.getByRole('button', { name: 'Submit homework' }).click()
      await expect(studentCard.getByText('Waiting for teacher review.')).toBeVisible()
      await expect(studentCard.getByText(answer, { exact: true })).toBeVisible()
      console.log('[real-e2e] learner homework submission verified')

      await page.reload()
      await teacherCard.getByRole('button', { name: /Review submissions/ }).click()
      const gradeCard = page.getByRole('article').filter({ has: page.getByRole('heading', { name: enrolled.credentials.fullName, exact: true }) })
      await expect(gradeCard.getByText(answer, { exact: true })).toBeVisible()
      await gradeCard.getByRole('spinbutton', { name: 'Marks for ' + enrolled.credentials.fullName, exact: true }).fill('8')
      await gradeCard.getByRole('textbox', { name: 'Private feedback', exact: true }).fill(feedback)
      await gradeCard.getByRole('button', { name: 'Save grade and feedback' }).click()
      await expect(gradeCard.getByText(/8 \/ 10 marks/)).toBeVisible()
      await studentPage.reload()
      await expect(studentCard.getByText('Marks: 8 / 10')).toBeVisible()
      await expect(studentCard.getByText(feedback, { exact: true })).toBeVisible()
      await outsidePage.goto('/assignments')
      await expect(outsidePage.getByText('No homework on this page')).toBeVisible()
      await expect(outsidePage.getByText(title, { exact: true })).toHaveCount(0)
      await expect(outsidePage.getByText(feedback, { exact: true })).toHaveCount(0)
      console.log('[real-e2e] homework marks, private feedback and outsider boundary verified')
    })

    await test.step('publish a class deadline announcement and withdraw it', async () => {
      const title = `Revision deadline ${run}`
      const message = 'Revise the definition of even integers before the next class.'
      await page.goto('/announcements')
      await expect(page.getByRole('heading', { name: 'Announcements & deadlines' })).toBeVisible()
      await page.getByRole('button', { name: 'New announcement', exact: true }).click()
      await expect(page.getByRole('heading', { name: 'Publish a class announcement', exact: true })).toBeVisible()
      await chooseOption(page.getByRole('combobox', { name: 'Class *', exact: true }), subject.classId)
      await page.getByLabel('Title *', { exact: true }).fill(title)
      await page.getByLabel('Message *', { exact: true }).fill(message)
      const tomorrowIST = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit' })
        .format(new Date(Date.now() + 24 * 60 * 60 * 1000))
      await page.getByLabel('Due date (optional, IST)', { exact: true }).fill(tomorrowIST)
      await page.getByRole('button', { name: 'Publish announcement' }).click()
      await expect(page.getByText('Announcement published in the class feed.')).toBeVisible()
      const announcement = page.getByRole('article').filter({ has: page.getByRole('heading', { name: title, exact: true }) })
      await expect(announcement.getByText(message, { exact: true })).toBeVisible()

      await studentPage.goto('/announcements')
      const studentAnnouncement = studentPage.getByRole('article').filter({ has: studentPage.getByRole('heading', { name: title, exact: true }) })
      await expect(studentAnnouncement.getByText(message, { exact: true })).toBeVisible()
      await expect(studentAnnouncement.getByText(/Due in 1 day/)).toBeVisible()
      await expect(studentPage.getByRole('button', { name: 'New announcement' })).toHaveCount(0)
      await outsidePage.goto('/announcements')
      await expect(outsidePage.getByRole('heading', { name: 'No announcements yet' })).toBeVisible()
      await expect(outsidePage.getByText(title, { exact: true })).toHaveCount(0)
      console.log('[real-e2e] class announcement deadline and audience verified')

      page.once('dialog', dialog => dialog.accept())
      await announcement.getByRole('button', { name: 'Withdraw announcement' }).click()
      await expect(page.getByText('Announcement withdrawn from the class feed.')).toBeVisible()
      await studentPage.reload()
      await expect(studentPage.getByRole('heading', { name: 'Announcements & deadlines' })).toBeVisible()
      await expect(studentPage.getByText('Loading class announcements…')).toHaveCount(0)
      await expect(studentPage.getByRole('heading', { name: 'Announcements are unavailable' })).toHaveCount(0)
      await expect(studentPage.getByRole('heading', { name: title, exact: true })).toHaveCount(0)
      console.log('[real-e2e] class announcement withdrawal verified')
    })
  } finally {
    await studentContext.close()
    await outsideContext.close()
  }
})
