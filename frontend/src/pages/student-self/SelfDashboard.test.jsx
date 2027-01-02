// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import SelfDashboard from './SelfDashboard'
import api, { getProgressOverview, getExams, getMyDoubts, getSubjects } from '../../services/apiService'

vi.mock('../../context/auth-context', () => ({
  useAuth: () => ({ user: { id: 12, role: 'student' }, userFullName: 'Adult Learner' }),
}))
vi.mock('../../services/apiService', () => ({
  default: { get: vi.fn() }, getProgressOverview: vi.fn(), getExams: vi.fn(), getMyDoubts: vi.fn(), getSubjects: vi.fn(),
}))
describe('Study dashboard', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.get.mockResolvedValue({ data: { recommendations: [{ chapterId: 'fractions-4', title: 'Fractions', reason: 'Revise a foundational chapter.', kind: 'NEXT', grade: 4, subject: 'Mathematics' }] } })
    getProgressOverview.mockResolvedValue({ data: { topicsCompleted: 3, totalTopics: 4, overallProgress: 75, subjectProgress: [{ subjectId: 2, completionPercentage: 75, topicsCompleted: 3, totalTopics: 4 }] } })
    getExams.mockResolvedValue({ data: [{ id: 4, title: 'Practice assessment', status: 'active' }] })
    getMyDoubts.mockResolvedValue({ data: [] })
    getSubjects.mockResolvedValue({ data: [{ id: 2, name: 'Mathematics' }] })
  })
  afterEach(cleanup)

  it('makes the Library the primary destination and keeps course subjects, notes and teacher follow-up accessible', async () => {
    render(<MemoryRouter><SelfDashboard /></MemoryRouter>)
    expect(screen.getByRole('link', { name: 'Open Study Library' })).toHaveAttribute('href', '/curriculum')
    expect(screen.getByRole('link', { name: 'Open Study Library' })).toHaveClass('hero-btn-primary')
    expect(screen.getByRole('link', { name: /Course Subjects/ })).toHaveAttribute('href', '/my-learning')
    expect(screen.getByRole('link', { name: /Subject Notes/ })).toHaveAttribute('href', '/subjects')
    expect(screen.getByRole('link', { name: 'AI Chat' })).toHaveAttribute('href', '/assistant')
    expect(screen.getByRole('link', { name: /Doubts & Teacher Help/ })).toHaveAttribute('href', '/doubts')
    expect(await screen.findByText('Practice assessment')).toBeInTheDocument()
    expect(await within(screen.getByRole('region', { name: 'Recommended for you' })).findByRole('link', { name: /Fractions/ }, { timeout: 5000 })).toHaveAttribute('href', '/curriculum/fractions-4')
    expect(api.get).toHaveBeenCalledWith('/api/curriculum/recommendations', { params: {} })
    expect(screen.getByRole('link', { name: 'View progress' })).toHaveAttribute('href', '/progress')
    expect(screen.queryByText('Notifications')).not.toBeInTheDocument()
  }, 15000)

  it('preserves actual progress and doubt information when the exam endpoint fails', async () => {
    getExams.mockRejectedValueOnce(new Error('Unavailable'))
    getMyDoubts.mockResolvedValueOnce({ data: [{ id: 8, question: 'Explain variables', status: 'pending', subjectName: 'Mathematics' }] })
    render(<MemoryRouter><SelfDashboard /></MemoryRouter>)
    expect(await screen.findByText('Exam information is unavailable.')).toBeInTheDocument()
    expect(screen.getByText(/Explain variables/)).toBeInTheDocument()
    expect(within(screen.getByText('Course topics completed').closest('.stat-card')).getByText('3')).toBeInTheDocument()
    expect(within(screen.getByText('Active exams').closest('.stat-card')).getByText('—')).toBeInTheDocument()
  })
})
