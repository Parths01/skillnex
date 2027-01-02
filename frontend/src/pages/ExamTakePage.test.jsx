// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import toast from 'react-hot-toast'
import { getExamQuestions, startExamAttempt, submitExamAttempt } from '../services/apiService'
import ExamTakePage from './ExamTakePage'

vi.mock('../services/apiService', () => ({
  default: { post: vi.fn() },
  getExamQuestions: vi.fn(),
  startExamAttempt: vi.fn(),
  submitExamAttempt: vi.fn(),
}))
vi.mock('../components/proctoring/ProctoringMonitor', () => ({ default: () => null }))
vi.mock('react-hot-toast', () => ({
  default: { error: vi.fn(), success: vi.fn() },
}))

function ExamResult() {
  const { state } = useLocation()
  return <p>Result score: {state.result.score}</p>
}

describe('ExamTakePage', () => {
  afterEach(cleanup)
  beforeEach(() => {
    vi.clearAllMocks()
    getExamQuestions.mockResolvedValue({
      data: [
        { id: 1, questionText: 'Question one', optionA: 'Alpha', optionB: 'Beta' },
        { id: 2, questionText: 'Question two', optionA: 'Gamma', optionB: 'Delta' },
      ],
    })
    startExamAttempt.mockResolvedValue({ data: { id: 44, durationMinutes: 30 } })
    submitExamAttempt.mockResolvedValue({ data: { score: 2, totalMarks: 2 } })
  })

  it('starts an attempt, records answers, submits and displays the result', async () => {
    render(
      <MemoryRouter initialEntries={['/exams/12/take']}>
        <Routes>
          <Route path="/exams/:examId/take" element={<ExamTakePage />} />
          <Route path="/exams/result/:attemptId" element={<ExamResult />} />
        </Routes>
      </MemoryRouter>
    )

    expect(await screen.findByText('Question one')).toBeInTheDocument()
    expect(startExamAttempt).toHaveBeenCalledWith('12')
    fireEvent.click(screen.getByRole('button', { name: /Alpha/ }))
    fireEvent.click(screen.getByRole('button', { name: /Next/ }))
    expect(screen.getByText('Question two')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /Delta/ }))
    fireEvent.click(screen.getByRole('button', { name: 'Submit Exam' }))

    expect(await screen.findByText('Result score: 2')).toBeInTheDocument()
    expect(submitExamAttempt).toHaveBeenCalledWith(44, { 1: 'A', 2: 'B' })
    expect(toast.success).toHaveBeenCalledWith('Exam submitted!')
  })
  it('uses the remaining server deadline when a student resumes an attempt', async () => {
    startExamAttempt.mockResolvedValue({ data: { id: 44, status: 'in_progress', remainingSeconds: 90 } })
    render(
      <MemoryRouter initialEntries={['/exams/12/take']}>
        <Routes><Route path="/exams/:examId/take" element={<ExamTakePage />} /></Routes>
      </MemoryRouter>
    )
    expect(await screen.findByText('Question one')).toBeInTheDocument()
    expect(screen.getByText(/01:2[89]|01:30/)).toBeInTheDocument()
  })

})
