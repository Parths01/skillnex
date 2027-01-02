// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import api from '../../services/apiService'
import toast from 'react-hot-toast'
import AllUsers from './AllUsers'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 1, role: 'admin' } }) }))

vi.mock('../../services/apiService', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn() },
}))
vi.mock('react-hot-toast', () => ({
  default: { error: vi.fn(), success: vi.fn() },
}))

describe('Admin account creation', () => {
  afterEach(() => { cleanup(); vi.restoreAllMocks() })
  beforeEach(() => {
    vi.clearAllMocks()
    api.get.mockResolvedValue({ data: [] })
  })

  it('requires adulthood confirmation and sends it with the account request', async () => {
    render(<AllUsers />)
    fireEvent.click(await screen.findByRole('button', { name: 'Add user' }))
    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Adult Teacher' } })
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'teacher@example.test' } })
    fireEvent.change(screen.getByLabelText('Initial password'), { target: { value: 'password8' } })
    const checkbox = screen.getByRole('checkbox', { name: /person is 18 years of age or older/i })
    expect(checkbox).not.toBeChecked()
    expect(checkbox).toBeRequired()
    const form = screen.getByRole('button', { name: 'Create account' }).closest('form')
    fireEvent.submit(form)
    expect(api.post).not.toHaveBeenCalled()
    expect(toast.error).toHaveBeenCalledWith('Confirm that this person is at least 18 years old.')
    api.post.mockResolvedValue({ data: { id: 42, fullName: 'Adult Teacher', email: 'teacher@example.test', role: 'teacher' } })
    fireEvent.click(checkbox)
    fireEvent.submit(form)
    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/api/users', {
      fullName: 'Adult Teacher', email: 'teacher@example.test', password: 'password8', role: 'teacher', ageConfirmed: true,
    }))
    expect(await screen.findByText('Adult Teacher')).toBeInTheDocument()
  })

  it('protects admin and self rows and confirms learner/staff status updates', async () => {
    api.get.mockResolvedValueOnce({ data: [
      { id: 1, fullName: 'Current Admin', role: 'admin', email: 'admin@example.test', isActive: true },
      { id: 2, fullName: 'Other Admin', role: 'admin', email: 'other@example.test', isActive: true },
      { id: 3, fullName: 'Adult Learner', role: 'student', email: 'learner@example.test', isActive: true },
      { id: 4, fullName: 'Adult Teacher', role: 'teacher', email: 'teacher@example.test', isActive: false },
    ] })
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    render(<AllUsers />)
    const deactivate = await screen.findByRole('button', { name: 'Deactivate Adult Learner' })
    expect(screen.queryByRole('button', { name: 'Deactivate Current Admin' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Deactivate Other Admin' })).not.toBeInTheDocument()
    fireEvent.click(deactivate)
    expect(api.put).not.toHaveBeenCalled()
    confirm.mockReturnValue(true)
    api.put.mockResolvedValueOnce({ data: { id: 3, isActive: false } })
    fireEvent.click(deactivate)
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/users/3', { isActive: false }))
    expect(await screen.findByRole('button', { name: 'Re-enable Adult Learner' })).toBeInTheDocument()
    const learnerRow = screen.getByText('Adult Learner').closest('tr')
    expect(within(learnerRow).getByText('Suspended')).toBeInTheDocument()
    const activeCard = screen.getByText('Active users').closest('.users-summary-card')
    expect(within(activeCard).getByText('2')).toBeInTheDocument()

    api.put.mockResolvedValueOnce({ data: { id: 4, isActive: true } })
    fireEvent.click(screen.getByRole('button', { name: 'Re-enable Adult Teacher' }))
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/users/4', { isActive: true }))
    expect(await screen.findByRole('button', { name: 'Deactivate Adult Teacher' })).toBeInTheDocument()
    expect(within(activeCard).getByText('3')).toBeInTheDocument()
  })
})
