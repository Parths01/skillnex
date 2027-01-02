// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import TeacherAssignments from './TeacherAssignments'
import { getClasses, getSubjects } from '../../services/apiService'
import { listAssignments, createAssignment, publishAssignment, listAssignmentSubmissions, gradeAssignment } from '../../services/assignmentApi'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 9 } }) }))
vi.mock('../../services/apiService', () => ({ getClasses: vi.fn(), getSubjects: vi.fn() }))
vi.mock('../../services/assignmentApi', () => ({
  listAssignments: vi.fn(), createAssignment: vi.fn(), editAssignment: vi.fn(), publishAssignment: vi.fn(), listAssignmentSubmissions: vi.fn(), gradeAssignment: vi.fn(),
}))

const draft = { id: 5, classId: 1, className: 'MCA A', subjectId: 2, subjectName: 'Algorithms', title: 'Homework 1', instructions: 'Explain queues.', maxMarks: 20, dueAt: '2027-06-01T12:00:00Z', status: 'DRAFT', submissionCount: 0 }
const published = { ...draft, status: 'PUBLISHED', submissionCount: 1 }
describe('Teacher homework', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getClasses.mockResolvedValue({ data: [{ id: 1, name: 'MCA A' }] })
    getSubjects.mockResolvedValue({ data: [{ id: 2, name: 'Algorithms', classId: 1, teacherId: 9 }, { id: 3, name: 'Other teacher', classId: 1, teacherId: 10 }] })
  })
  afterEach(cleanup)

  it('creates a draft from owned class/subject options and publishes it', async () => {
    listAssignments.mockResolvedValueOnce({ data: { items: [], hasMore: false } }).mockResolvedValue({ data: { items: [draft], hasMore: false } })
    createAssignment.mockResolvedValue({ data: draft })
    publishAssignment.mockResolvedValue({ data: published })
    render(<TeacherAssignments />)
    const create = screen.getByRole('button', { name: 'Create homework' })
    await waitFor(() => expect(create).toBeEnabled())
    fireEvent.click(create)
    fireEvent.change(screen.getByRole('combobox', { name: 'Class', exact: true }), { target: { value: '1' } })
    expect(screen.queryByRole('option', { name: 'Other teacher' })).not.toBeInTheDocument()
    fireEvent.change(screen.getByRole('combobox', { name: 'Subject', exact: true }), { target: { value: '2' } })
    fireEvent.change(screen.getByLabelText('Title'), { target: { value: 'Homework 1' } })
    fireEvent.change(screen.getByLabelText('Instructions'), { target: { value: 'Explain queues.' } })
    fireEvent.change(screen.getByLabelText('Due date and time (local)'), { target: { value: '2027-06-01T12:00' } })
    fireEvent.change(screen.getByLabelText('Maximum marks'), { target: { value: '20' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save draft' }))
    await waitFor(() => expect(createAssignment).toHaveBeenCalledWith(expect.objectContaining({ classId: 1, subjectId: 2, title: 'Homework 1', maxMarks: 20 })))
    fireEvent.click(await screen.findByRole('button', { name: 'Publish homework' }))
    expect(await screen.findByRole('button', { name: 'Review submissions (1)' })).toBeInTheDocument()
    expect(publishAssignment).toHaveBeenCalledWith(5)
  })

  it('reviews real submissions and saves teacher-provided marks and feedback', async () => {
    listAssignments.mockResolvedValue({ data: { items: [published], hasMore: false } })
    const submitted = { id: 8, studentName: 'Learner One', text: 'Queue explanation.', submittedAt: '2027-01-01T10:00:00Z', score: null }
    listAssignmentSubmissions.mockResolvedValue({ data: { items: [submitted], hasMore: false } })
    gradeAssignment.mockResolvedValue({ data: { ...submitted, score: 18, feedback: 'Good work', gradedAt: '2027-01-01T12:00:00Z' } })
    render(<TeacherAssignments />)
    fireEvent.click(await screen.findByRole('button', { name: 'Review submissions (1)' }))
    expect(await screen.findByText('Queue explanation.')).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Marks for Learner One'), { target: { value: '18' } })
    fireEvent.change(screen.getByLabelText('Private feedback'), { target: { value: 'Good work' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save grade and feedback' }))
    expect(await screen.findByRole('button', { name: 'Update grade and feedback' })).toBeInTheDocument()
    expect(gradeAssignment).toHaveBeenCalledWith(5, 8, { score: 18, feedback: 'Good work' })
  })

  it('reports real list errors instead of claiming no homework', async () => {
    listAssignments.mockRejectedValue(new Error('unavailable'))
    render(<TeacherAssignments />)
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load homework assignments.')
    expect(screen.queryByText('No homework assignments on this page.')).not.toBeInTheDocument()
  })
})
