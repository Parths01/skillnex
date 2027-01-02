import { randomBytes, randomUUID } from 'node:crypto'
import { expect, test } from '@playwright/test'
import process from 'node:process'

const seedPassword = process.env.SKILLNEX_DEV_SEED_PASSWORD
if (!seedPassword) throw new Error('Real backend test seed password must come from the Playwright configuration')

test('student logs in, completes a seeded exam, and reloads the saved result', async ({ page, request }) => {
  const credentials = {
    email: `playwright-${randomUUID()}@example.test`,
    password: randomBytes(18).toString('base64url'),
    fullName: 'Playwright E2E Student',
    role: 'student',
    ageConfirmed: true,
  }
  const registration = await request.post('http://127.0.0.1:8080/api/auth/register', {
    data: credentials,
  })
  expect(registration.status()).toBe(201)
  const learner = await registration.json()

  // The seeded exam belongs to a class. Provision actual enrollment as the dev-only fixture admin.
  const adminLogin = await request.post('http://127.0.0.1:8080/api/auth/login', {
    data: { email: 'admin@skillnex.com', password: seedPassword },
  })
  expect(adminLogin.status()).toBe(200)
  const admin = await adminLogin.json()
  const headers = { Authorization: `Bearer ${admin.token}` }
  const classes = await request.get('http://127.0.0.1:8080/api/classes', { headers })
  expect(classes.status()).toBe(200)
  const schoolClass = (await classes.json()).find(item => item.name === 'Class 10 - A')
  expect(schoolClass).toBeTruthy()
  const enrollment = await request.post('http://127.0.0.1:8080/api/classes/enroll', {
    headers, data: { studentId: learner.id, classId: schoolClass.id },
  })
  expect(enrollment.status()).toBe(201)

  await page.goto('/login')
  await page.getByLabel('Email').fill(credentials.email)
  await page.getByLabel('Password').fill(credentials.password)
  await page.getByRole('button', { name: 'Sign In' }).click()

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
  const login = await request.post('http://127.0.0.1:8080/api/auth/login', { data: credentials })
  expect(login.status()).toBe(200)
  const session = await login.json()
  const headers = { Authorization: `Bearer ${session.token}` }
  const subjectsResponse = await request.get('http://127.0.0.1:8080/api/subjects', { headers })
  expect(subjectsResponse.status()).toBe(200)
  const subject = (await subjectsResponse.json()).find(item => item.teacherId === session.id)
  expect(subject).toBeTruthy()
  const title = `Teacher review ${randomUUID()}`
  const draftResponse = await request.post('http://127.0.0.1:8080/api/exams', {
    headers, data: { subjectId: subject.id, title, scheduledAt: '2090-01-01T00:00:00',
      durationMinutes: 15, publish: false, questions: [{ questionText: 'Which is first?', optionA: 'One', optionB: 'Two',
        correctOption: 'A', marks: 2 }] },
  })
  expect(draftResponse.status()).toBe(201)
  const draft = await draftResponse.json()
  expect(draft.status).toBe('draft')
  await page.goto('/login')
  await page.getByLabel('Email').fill(credentials.email)
  await page.getByLabel('Password').fill(credentials.password)
  await page.getByRole('button', { name: 'Sign In' }).click()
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
  const publishedResponse = await request.get(`http://127.0.0.1:8080/api/exams/${draft.id}`, { headers })
  expect(publishedResponse.status()).toBe(200)
  expect((await publishedResponse.json()).status).toBe('scheduled')
})
