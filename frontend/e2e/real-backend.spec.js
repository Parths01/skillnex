import { randomBytes, randomUUID } from 'node:crypto'
import { expect, test } from '@playwright/test'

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
