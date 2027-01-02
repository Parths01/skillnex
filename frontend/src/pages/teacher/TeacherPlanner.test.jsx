// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { fireEvent, render, screen, waitFor, cleanup } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import TeacherPlanner from './TeacherPlanner'
import api, { getClasses, getSubjects, getTopics } from '../../services/apiService'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 9 } }) }))
vi.mock('../../services/apiService', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
  getClasses: vi.fn(), getSubjects: vi.fn(), getTopics: vi.fn(),
}))

const groups = [{ id: 11, name: 'College A' }, { id: 12, name: 'College B' }]
const subjects = [{ id: 21, teacherId: 9, classId: 11, name: 'Data structures' },
  { id: 22, teacherId: 9, classId: 12, name: 'Algorithms' },
  { id: 23, teacherId: 4, classId: 11, name: 'Another teacher topic' }]
const saved = { id: 41, classId: 11, topicId: 31, title: 'Lesson on sets', notes: 'Practice activities', status: 'planned', plannedDate: '2027-02-10' }

describe('TeacherPlanner', () => {
  afterEach(cleanup)
  beforeEach(() => {
    vi.resetAllMocks()
    getClasses.mockResolvedValue({ data: groups })
    getSubjects.mockResolvedValue({ data: subjects })
    getTopics.mockImplementation(id => Promise.resolve({ data: [{ id: Number(id) + 10, title: Number(id) === 21 ? 'Sets' : 'Other lesson' }] }))
    api.get.mockResolvedValue({ data: [], page: { totalPages: 0 } })
  })

  it('adds an assigned-class lesson and lets the teacher record completion', async () => {
    api.get.mockResolvedValueOnce({ data: [] }).mockResolvedValueOnce({ data: [saved] })
      .mockResolvedValueOnce({ data: [{ ...saved, status: 'completed' }] })
    api.post.mockResolvedValue({ data: saved })
    api.put.mockResolvedValue({ data: { ...saved, status: 'completed' } })
    render(<TeacherPlanner />)
    expect(await screen.findByText('No lesson plans')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'New lesson plan' }))
    await screen.findByRole('option', { name: 'Sets' })
    fireEvent.change(screen.getByLabelText('Lesson title'), { target: { value: saved.title } })
    fireEvent.change(screen.getByLabelText('Lesson date'), { target: { value: saved.plannedDate } })
    fireEvent.change(screen.getByLabelText('Preparation notes'), { target: { value: saved.notes } })
    fireEvent.change(screen.getByLabelText('Curriculum topic (optional)'), { target: { value: '31' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save plan' }))
    expect(await screen.findByText(saved.title)).toBeInTheDocument()
    expect(api.post).toHaveBeenCalledWith('/api/teacher/plans', { classId: 11, topicId: 31, title: saved.title,
      notes: saved.notes, status: 'planned', plannedDate: saved.plannedDate })
    fireEvent.click(screen.getByRole('button', { name: 'Edit' }))
    fireEvent.change(screen.getByLabelText('Plan status'), { target: { value: 'completed' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save plan' }))
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/teacher/plans/41', expect.objectContaining({ status: 'completed' })))
    expect(await screen.findByText('Plan updated.')).toBeInTheDocument()
    await waitFor(() => expect(screen.getByText('Completed')).toBeInTheDocument())
    expect(getTopics).not.toHaveBeenCalledWith('23')
  })

  it('keeps classes isolated and reports authorization failures without showing prior records', async () => {
    api.get.mockResolvedValueOnce({ data: [saved] }).mockRejectedValueOnce({ response: { status: 403 } })
    render(<TeacherPlanner />)
    expect(await screen.findByText(saved.title)).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Assigned class'), { target: { value: '12' } })
    expect(await screen.findByText(/Access to this class has changed/)).toBeInTheDocument()
    expect(screen.queryByText(saved.title)).not.toBeInTheDocument()
    expect(api.get).toHaveBeenLastCalledWith('/api/teacher/plans', { params: { classId: 12, page: 0, size: 20 } })
    expect(screen.getByRole('button', { name: 'New lesson plan' })).toBeDisabled()
  })

  it('paginates, edits and deletes without implying an unconfirmed save', async () => {
    api.get.mockResolvedValueOnce({ data: [saved], page: { totalPages: 2 } })
      .mockResolvedValueOnce({ data: [{ ...saved, id: 42, title: 'Next lesson' }], page: { totalPages: 2 } })
      .mockResolvedValueOnce({ data: [], page: { totalPages: 0 } })
    api.delete.mockResolvedValue({})
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    render(<TeacherPlanner />)
    await screen.findByText(saved.title)
    fireEvent.click(screen.getByRole('button', { name: 'Next' }))
    expect(await screen.findByText('Next lesson')).toBeInTheDocument()
    expect(api.get).toHaveBeenLastCalledWith('/api/teacher/plans', { params: { classId: 11, page: 1, size: 20 } })
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    await waitFor(() => expect(api.delete).toHaveBeenCalledWith('/api/teacher/plans/42'))
    expect(await screen.findByText('Plan deleted.')).toBeInTheDocument()
    window.confirm.mockRestore()
  })
})
