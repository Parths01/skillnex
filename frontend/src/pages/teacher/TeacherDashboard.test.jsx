// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import TeacherDashboard from './TeacherDashboard'
import api, { getClasses, getExams, getSubjects } from '../../services/apiService'

vi.mock('../../context/auth-context', () => ({
  useAuth: () => ({ user: { id: 12, role: 'teacher' }, userFullName: 'Adult Teacher' }),
}))
vi.mock('../../services/apiService', () => ({
  default: { get: vi.fn() }, getClasses: vi.fn(), getExams: vi.fn(), getSubjects: vi.fn(),
}))

describe('Teacher dashboard', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getSubjects.mockResolvedValue({ data: [
      { id: 2, name: 'Mathematics', teacherId: '12', classId: 7 },
      { id: 3, name: 'Another teacher subject', teacherId: 99, classId: 8 },
    ] })
    getClasses.mockResolvedValue({ data: [{ id: 7, name: 'My class' }, { id: 8, name: 'Other class' }] })
    getExams.mockResolvedValue({ data: [
      { id: 4, title: 'My practice assessment', createdBy: '12', status: 'active', durationMinutes: 30, totalMarks: 20 },
      { id: 5, title: 'Other teacher assessment', createdBy: 99, status: 'active' },
      { id: 6, title: 'My draft', createdBy: 12, status: 'draft' },
    ], page: { number: 0, totalPages: 1, last: true } })
    api.get.mockResolvedValue({ data: [
      { id: 1, subjectId: 2, status: 'open' }, { id: 2, subjectId: 2, status: 'answered' },
      { id: 3, subjectId: 3, status: 'open' }, { id: 4, subjectId: null, status: 'open' },
    ] })
  })
  afterEach(cleanup)

  function display() { render(<MemoryRouter><TeacherDashboard /></MemoryRouter>) }

  it('uses real teacher-specific records and does not display fictional activity analytics', async () => {
    display()
    expect(await screen.findByText('My practice assessment', {}, { timeout: 5000 })).toBeInTheDocument()
    expect(screen.queryByText('68.4%')).not.toBeInTheDocument()
    expect(screen.queryByText('12.8%')).not.toBeInTheDocument()
    expect(screen.queryByText('Other teacher assessment')).not.toBeInTheDocument()
    expect(screen.queryByText('Another teacher subject')).not.toBeInTheDocument()
    expect(within(screen.getByText('My classes').closest('.teacher-kpi')).getByText('1')).toBeInTheDocument()
    expect(within(screen.getByText('Active exams').closest('.teacher-kpi')).getByText('1')).toBeInTheDocument()
    expect(within(screen.getByText('Active exams').closest('.teacher-kpi')).getByText('2 owned assessments')).toBeInTheDocument()
    expect(within(screen.getByText('Assigned open doubts').closest('.teacher-kpi')).getByText('1')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /View assigned classes and rosters/ })).toHaveAttribute('href', '/classes')
    expect(getExams).toHaveBeenCalledWith({ page: 0, size: 100, sort: 'id,desc' })
  }, 15000)

  it('does not misrepresent partially loaded exam pages as a full total', async () => {
    getExams.mockResolvedValueOnce({ data: [], page: { number: 0, totalPages: 3, last: false, totalElements: 250 } })
    display()
    expect(await screen.findByText('No active exams in the loaded page.')).toBeInTheDocument()
    expect(screen.getByText('Active exams (listed)')).toBeInTheDocument()
    expect(screen.queryByText('250 owned assessments')).not.toBeInTheDocument()
  })

  it('shows unavailable rather than zero for failed resources while preserving successfully loaded records', async () => {
    getClasses.mockRejectedValueOnce(new Error('Unavailable'))
    display()
    expect(await screen.findByText('My practice assessment')).toBeInTheDocument()
    expect(within(screen.getByText('My classes').closest('.teacher-kpi')).getByText('—')).toBeInTheDocument()
    expect(within(screen.getByText('My classes').closest('.teacher-kpi')).getByText('Unavailable')).toBeInTheDocument()
    expect(within(screen.getByText('Assigned open doubts').closest('.teacher-kpi')).getByText('1')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Some teaching records are unavailable')
  })
})
