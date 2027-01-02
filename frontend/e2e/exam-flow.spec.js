import { expect, test } from '@playwright/test'

test('student signs in, takes an exam, and sees the result', async ({ page }) => {
  let submittedAnswers

  await page.addInitScript(() => {
    Object.defineProperty(navigator, 'mediaDevices', {
      configurable: true,
      value: {
        getUserMedia: () => Promise.reject(new Error('Camera not available in mocked E2E')),
      },
    })
  })

  await page.route('**/api/**', async (route) => {
    const request = route.request()
    const { pathname } = new URL(request.url())
    const method = request.method()

    if (method === 'POST' && pathname === '/api/auth/login') {
      await route.fulfill({
        json: {
          token: 'mock-e2e-token',
          id: 7,
          userId: 7,
          email: 'student@example.test',
          fullName: 'E2E Student',
          role: 'student',
        },
      })
      return
    }

    if (method === 'GET' && pathname === '/api/exams') {
      await route.fulfill({
        json: {
          content: [{
            id: 1,
            title: 'E2E Science Exam',
            description: 'A mock exam for the browser flow.',
            durationMinutes: 30,
            totalMarks: 1,
            status: 'active',
            isProctored: false,
          }],
          number: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
          first: true,
          last: true,
        },
      })
      return
    }

    if (method === 'GET' && pathname === '/api/exams/student/7/attempts') {
      await route.fulfill({ json: { content: [], number: 0, size: 20, totalElements: 0, totalPages: 0 } })
      return
    }

    if (method === 'GET' && pathname === '/api/exams/1/questions') {
      await route.fulfill({
        json: {
          content: [{
            id: 101,
            examId: 1,
            questionText: 'Which planet is known as the Red Planet?',
            optionA: 'Venus',
            optionB: 'Mars',
            optionC: 'Jupiter',
            marks: 1,
          }],
          number: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
        },
      })
      return
    }

    if (method === 'POST' && pathname === '/api/exams/1/start') {
      await route.fulfill({ status: 201, json: { id: 44, examId: 1, durationMinutes: 30 } })
      return
    }

    if (method === 'POST' && pathname === '/api/exams/attempts/44/submit') {
      submittedAnswers = request.postDataJSON()
      await route.fulfill({
        json: {
          attemptId: 44,
          examId: 1,
          examTitle: 'E2E Science Exam',
          score: 1,
          totalMarks: 1,
          percentage: 100,
          status: 'completed',
          correctAnswers: 1,
          wrongAnswers: 0,
          reviewItems: [{
            questionText: 'Which planet is known as the Red Planet?',
            studentAnswer: 'B',
            correctAnswer: 'B',
          }],
        },
      })
      return
    }

    if (method === 'GET' && pathname.startsWith('/api/')) {
      await route.fulfill({ json: [] })
      return
    }

    await route.fulfill({ json: {} })
  })

  await page.goto('/login')
  await page.getByLabel('Email').fill('student@example.test')
  const passwordField = page.getByLabel('Password', { exact: true })
  await expect(passwordField).toHaveAttribute('type', 'password')
  await passwordField.fill('student-password')
  await page.getByRole('button', { name: 'Show password', exact: true }).click()
  await expect(passwordField).toHaveAttribute('type', 'text')
  await expect(passwordField).toHaveValue('student-password')
  await page.getByRole('button', { name: 'Hide password', exact: true }).click()
  await expect(passwordField).toHaveAttribute('type', 'password')
  await expect(passwordField).toHaveValue('student-password')
  await page.getByRole('button', { name: 'Sign In' }).click()

  await page.getByRole('navigation').getByRole('link', { name: 'Exams', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Examinations' })).toBeVisible()
  await page.getByRole('button', { name: /Start Exam/ }).click()

  await expect(page.getByRole('heading', { name: 'Which planet is known as the Red Planet?' })).toBeVisible()
  await page.getByRole('button', { name: 'B Mars' }).click()
  await page.getByRole('button', { name: 'Submit Exam' }).click()

  await expect(page).toHaveURL(/\/exams\/result\/44$/)
  await expect(page.getByRole('heading', { name: 'Well Done!' })).toBeVisible()
  await expect(page.getByText('100.0%', { exact: true })).toBeVisible()
  await expect(page.getByText('Your answer: B')).toBeVisible()
  expect(submittedAnswers).toEqual({ '101': 'B' })
})
