// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import StudentAssignments from './StudentAssignments'
import { listAssignments, submitAssignment } from '../../services/assignmentApi'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 3 } }) }))
vi.mock('../../services/assignmentApi', () => ({ listAssignments: vi.fn(), submitAssignment: vi.fn() }))

const open = { id: 10, title: 'Homework 1', instructions: 'Explain queues.', className: 'MCA A', subjectName: 'Algorithms', maxMarks: 20, dueAt: new Date(Date.now() + 86400000).toISOString(), status: 'PUBLISHED', ownSubmission: null }

describe('Student homework', () => {
  beforeEach(() => vi.clearAllMocks())
  afterEach(cleanup)

  it('submits final text and displays the actual private grade after refresh', async () => {
    const submitted = { id: 11, text: 'My queue explanation', submittedAt: '2027-01-01T10:00:00Z', score: null }
    listAssignments.mockResolvedValueOnce({ data: { items: [open], hasMore: false } })
      .mockResolvedValueOnce({ data: { items: [{ ...open, ownSubmission: { ...submitted, score: 18, feedback: 'Good work' } }], hasMore: false } })
    submitAssignment.mockResolvedValue({ data: submitted })
    render(<StudentAssignments />)
    fireEvent.change(await screen.findByLabelText('Your homework response'), { target: { value: submitted.text } })
    fireEvent.click(screen.getByRole('button', { name: 'Submit homework' }))
    expect(await screen.findByText('Waiting for teacher review.')).toBeInTheDocument()
    expect(submitAssignment).toHaveBeenCalledWith(10, submitted.text)
    expect(screen.queryByRole('button', { name: 'Submit homework' })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Refresh' }))
    expect(await screen.findByText('Marks: 18 / 20')).toBeInTheDocument()
    expect(screen.getByText('Good work')).toBeInTheDocument()
  })

  it('does not falsely mark a rejected late submit as submitted', async () => {
    listAssignments.mockResolvedValue({ data: { items: [open], hasMore: false } })
    submitAssignment.mockRejectedValue({ response: { status: 409 } })
    render(<StudentAssignments />)
    fireEvent.change(await screen.findByLabelText('Your homework response'), { target: { value: 'My homework' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submit homework' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('deadline may have passed')
    expect(screen.queryByText('Waiting for teacher review.')).not.toBeInTheDocument()
    await waitFor(() => expect(screen.getByRole('button', { name: 'Submit homework' })).toBeEnabled())
  })
})
