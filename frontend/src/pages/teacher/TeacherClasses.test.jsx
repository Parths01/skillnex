// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import TeacherClasses from './TeacherClasses'
import { getClasses, getClassStudents } from '../../services/apiService'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 9 } }) }))
vi.mock('../../services/apiService', () => ({ getClasses: vi.fn(), getClassStudents: vi.fn() }))

const assigned = [{ id: 1, name: 'MCA A', gradeLevel: 'MCA', academicYear: '2027' }, { id: 2, name: 'MCA B' }]
function renderPage() { return render(<MemoryRouter><TeacherClasses /></MemoryRouter>) }

describe('TeacherClasses', () => {
  afterEach(cleanup)
  beforeEach(() => vi.clearAllMocks())

  it('shows assigned classes and loads only the selected roster without disclosing contact details', async () => {
    getClasses.mockResolvedValue({ data: assigned })
    getClassStudents.mockResolvedValue({ data: [{ id: 3, fullName: 'Learner One', email: 'not-shown@example.test', isActive: true }] })
    renderPage()
    expect(await screen.findByText('2 assigned classes')).toBeInTheDocument()
    expect(getClassStudents).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: /MCA A/ }))
    expect(await screen.findByText('Learner One')).toBeInTheDocument()
    expect(screen.getByText('1 enrolled student')).toBeInTheDocument()
    expect(screen.queryByText('not-shown@example.test')).not.toBeInTheDocument()
    expect(getClassStudents).toHaveBeenCalledWith(1)
    expect(screen.queryByRole('button', { name: /enrol(l)? student/i })).not.toBeInTheDocument()
  })

  it('honestly distinguishes an empty class list from a load failure and allows retry', async () => {
    getClasses.mockRejectedValueOnce(new Error('unavailable')).mockResolvedValueOnce({ data: [] })
    renderPage()
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load assigned classes.')
    expect(screen.queryByText('No assigned classes')).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Retry classes' }))
    expect(await screen.findByText('No assigned classes')).toBeInTheDocument()
    expect(getClasses).toHaveBeenCalledTimes(2)
  })

  it('does not show the previous roster when a different class fails authorization', async () => {
    getClasses.mockResolvedValue({ data: assigned })
    getClassStudents.mockResolvedValueOnce({ data: [{ id: 3, fullName: 'First learner', isActive: true }] })
      .mockRejectedValueOnce({ response: { status: 403 } }).mockResolvedValueOnce({ data: [] })
    renderPage()
    fireEvent.click(await screen.findByRole('button', { name: /MCA A/ }))
    expect(await screen.findByText('First learner')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /MCA B/ }))
    expect(await screen.findByRole('alert')).toHaveTextContent('You no longer have access')
    expect(screen.queryByText('First learner')).not.toBeInTheDocument()
    expect(screen.queryByText('No enrolled students')).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Retry roster' }))
    expect(await screen.findByText('No enrolled students')).toBeInTheDocument()
    await waitFor(() => expect(getClassStudents).toHaveBeenCalledTimes(3))
  })
})
