// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { render, screen, cleanup, fireEvent } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import TeacherDoubts from './TeacherDoubts'
import api from '../../services/apiService'
vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 4, role: 'teacher' } }) }))
vi.mock('../../services/apiService', () => ({ default: { get: vi.fn(), put: vi.fn() } }))
vi.mock('react-hot-toast', () => ({ default: { success: vi.fn(), error: vi.fn() } }))
const doubt = { id: 10, studentId: 8, subjectName: 'Algorithms', question: 'Explain BFS', aiAnswer: 'Study explanation', status: 'answered' }
describe('Teacher doubts', () => {
  beforeEach(() => { vi.clearAllMocks(); api.get.mockResolvedValue({ data: [doubt] }) })
  afterEach(cleanup)
  it('keeps AI-answered questions pending teacher review and saves API-confirmed answers', async () => {
    render(<TeacherDoubts />)
    fireEvent.click(await screen.findByRole('button', { name: /Explain BFS/ }))
    expect(screen.getByText('1 Pending')).toBeInTheDocument()
    api.put.mockResolvedValueOnce({ data: { ...doubt, aiAnswer: 'Private generated draft' } })
    fireEvent.click(screen.getByRole('button', { name: 'Generate private AI draft' }))
    expect(await screen.findByText('Draft — not shared with student')).toBeInTheDocument()
    expect(screen.getByText('1 Pending')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Use draft in editor' }))
    api.put.mockResolvedValueOnce({ data: { ...doubt, teacherAnswer: 'Checked explanation from server' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submit Answer' }))
    expect(await screen.findByText('Checked explanation from server')).toBeInTheDocument()
    expect(screen.getByText('1 Answered')).toBeInTheDocument()
    expect(api.put).toHaveBeenLastCalledWith('/api/doubts/10/answer', { teacherAnswer: 'Private generated draft' })
  })
  it('reports retrieval error rather than a false empty inbox', async () => {
    api.get.mockRejectedValueOnce(new Error('Unavailable'))
    render(<TeacherDoubts />)
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load your assigned student doubts')
  })
})
