// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import AcademicManagement from './AcademicManagement'
import api, { createClass, enrollStudent, getClasses } from '../services/apiService'

vi.mock('../services/apiService', () => ({
  default: { get: vi.fn(), post: vi.fn() },
  getClasses: vi.fn(),
  createClass: vi.fn(),
  enrollStudent: vi.fn(),
}))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn(), success: vi.fn() } }))

describe('AcademicManagement', () => {
  afterEach(cleanup)
  beforeEach(() => {
    vi.clearAllMocks()
    getClasses.mockResolvedValue({ data: [] })
    api.get.mockImplementation((url, { params }) => Promise.resolve({
      data: params.role === 'teacher'
        ? [{ id: 7, fullName: 'Teacher One', email: 'teacher@example.test', isActive: true }]
        : [{ id: 3, fullName: 'Student One', email: 'student@example.test', isActive: true }],
      page: { totalPages: 1 },
    }))
  })

  it('lets an administrator create a class, enroll a student, and create a teacher-assigned subject', async () => {
    const onSubjectCreated = vi.fn()
    const created = { id: 12, name: 'MCA A' }
    createClass.mockResolvedValue({ data: created })
    enrollStudent.mockResolvedValue({ data: { id: 21 } })
    api.post.mockResolvedValue({ data: { id: 15, name: 'Algorithms' } })
    render(<AcademicManagement isAdmin onSubjectCreated={onSubjectCreated} />)
    const create = screen.getByRole('button', { name: 'Create class' })
    await waitFor(() => expect(create).toBeEnabled())
    fireEvent.change(screen.getByLabelText('Class name'), { target: { value: 'MCA A' } })
    fireEvent.click(create)
    await waitFor(() => expect(screen.getByLabelText('Enrollment class')).toHaveValue('12'))
    expect(createClass).toHaveBeenCalledWith({ name: 'MCA A', gradeLevel: null, academicYear: null })
    fireEvent.change(screen.getByLabelText('Student'), { target: { value: '3' } })
    fireEvent.click(screen.getByRole('button', { name: 'Enroll student' }))
    await waitFor(() => expect(enrollStudent).toHaveBeenCalledWith(12, { studentId: 3 }))
    fireEvent.change(screen.getByLabelText('Subject name'), { target: { value: 'Algorithms' } })
    fireEvent.change(screen.getByLabelText('Assign teacher'), { target: { value: '7' } })
    fireEvent.click(screen.getByRole('button', { name: 'Create subject' }))
    await waitFor(() => expect(onSubjectCreated).toHaveBeenCalledWith({ id: 15, name: 'Algorithms' }))
    expect(api.post).toHaveBeenCalledWith('/api/subjects', { name: 'Algorithms', description: null, classId: 12, teacherId: 7 })
  })

  it('creates a self-assigned teacher subject without loading administrator-only users', async () => {
    getClasses.mockResolvedValue({ data: [{ id: 12, name: 'MCA A' }] })
    api.post.mockResolvedValue({ data: { id: 15, name: 'Algorithms' } })
    const onSubjectCreated = vi.fn()
    render(<AcademicManagement isAdmin={false} onSubjectCreated={onSubjectCreated} />)
    const create = screen.getByRole('button', { name: 'Create subject' })
    await waitFor(() => expect(create).toBeEnabled())
    expect(api.get).not.toHaveBeenCalled()
    expect(screen.queryByRole('button', { name: 'Create class' })).not.toBeInTheDocument()
    expect(screen.queryByLabelText('Assign teacher')).not.toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Subject name'), { target: { value: 'Algorithms' } })
    fireEvent.change(screen.getByLabelText('Subject class'), { target: { value: '12' } })
    fireEvent.click(create)
    await waitFor(() => expect(onSubjectCreated).toHaveBeenCalledWith({ id: 15, name: 'Algorithms' }))
    expect(api.post).toHaveBeenCalledWith('/api/subjects', { name: 'Algorithms', description: null, classId: 12 })
  })
})
