// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { fireEvent, render, screen, waitFor, cleanup } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import QuestionBank from './QuestionBank'
import api, { getSubjects, getTopics } from '../../services/apiService'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 9 } }) }))
vi.mock('../../services/apiService', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
  getSubjects: vi.fn(), getTopics: vi.fn(), practiceQuestions: vi.fn(),
}))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn(), success: vi.fn() } }))

const tagged = { id: 41, questionText: 'Find two plus two', optionA: '4', optionB: '3', correctOption: 'A', marks: 2,
  practiceTopicId: 31, practiceDifficulty: 'easy' }
const legacy = { ...tagged, id: 42, questionText: 'Older question', practiceTopicId: null, practiceDifficulty: null }

describe('QuestionBank', () => {
  afterEach(cleanup)
  beforeEach(() => {
    vi.resetAllMocks()
    getSubjects.mockResolvedValue({ data: [{ id: 21, teacherId: 9, name: 'Maths' }, { id: 22, teacherId: 9, name: 'Science' },
      { id: 23, teacherId: 8, name: 'Not owned' }] })
    getTopics.mockResolvedValue({ data: [{ id: 31, title: 'Arithmetic' }] })
    api.get.mockResolvedValue({ data: [tagged, legacy], page: { totalPages: 1, totalElements: 2 } })
  })

  it('uses bounded server-side subject, search, topic, marks and real difficulty filters', async () => {
    api.get.mockResolvedValueOnce({ data: [tagged, legacy], page: { totalPages: 1, totalElements: 2 } })
      .mockResolvedValueOnce({ data: [tagged], page: { totalPages: 1, totalElements: 1 } })
    render(<QuestionBank />)
    expect(await screen.findByText(legacy.questionText)).toBeInTheDocument()
    expect(screen.getByText(/Uncategorized · Unrated/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Not owned' })).not.toBeInTheDocument()
    await screen.findByRole('option', { name: 'Arithmetic' })
    fireEvent.change(screen.getByLabelText('Filter by topic'), { target: { value: '31' } })
    fireEvent.change(screen.getByLabelText('Filter by difficulty'), { target: { value: 'easy' } })
    fireEvent.change(screen.getByLabelText('Exact marks (0 for all)'), { target: { value: '2' } })
    fireEvent.change(screen.getByLabelText('Search question text'), { target: { value: 'plus' } })
    fireEvent.click(screen.getByRole('button', { name: 'Apply filters' }))
    expect(await screen.findByText('1 matching questions')).toBeInTheDocument()
    expect(screen.queryByText(legacy.questionText)).not.toBeInTheDocument()
    expect(api.get).toHaveBeenLastCalledWith('/api/questions/bank/21',
      { params: { search: 'plus', topicId: '31', difficulty: 'easy', marks: '2', page: 0, size: 20 } })
  })

  it('preserves the selected topic and lets a teacher rate an existing question', async () => {
    api.get.mockResolvedValueOnce({ data: [tagged] }).mockResolvedValueOnce({ data: [{ ...tagged, practiceDifficulty: 'hard' }] })
    api.put.mockResolvedValue({ data: { ...tagged, practiceDifficulty: 'hard' } })
    render(<QuestionBank />)
    await screen.findByText(tagged.questionText)
    fireEvent.click(screen.getByRole('button', { name: 'Edit' }))
    expect(screen.getByLabelText('Practice topic')).toHaveValue('31')
    fireEvent.change(screen.getByLabelText('Teacher-rated difficulty'), { target: { value: 'hard' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save Question' }))
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/questions/41', expect.objectContaining({
      subjectId: 21, practiceTopicId: 31, practiceDifficulty: 'hard',
    })))
    expect(await screen.findByText(/Arithmetic · Hard/)).toBeInTheDocument()
  })

  it('clears prior subject state when switching to another inaccessible bank', async () => {
    api.get.mockResolvedValueOnce({ data: [tagged] }).mockRejectedValueOnce({ response: { status: 403 } })
    render(<QuestionBank />)
    await screen.findByText(tagged.questionText)
    fireEvent.click(screen.getByRole('button', { name: 'Science' }))
    expect(await screen.findByText('Could not load saved questions.')).toBeInTheDocument()
    expect(screen.queryByText(tagged.questionText)).not.toBeInTheDocument()
  })
})
