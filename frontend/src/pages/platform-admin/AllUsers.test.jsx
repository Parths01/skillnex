// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import api from '../../services/apiService'
import toast from 'react-hot-toast'
import AllUsers from './AllUsers'

vi.mock('../../services/apiService', () => ({
  default: { get: vi.fn(), post: vi.fn() },
}))
vi.mock('react-hot-toast', () => ({
  default: { error: vi.fn(), success: vi.fn() },
}))

describe('Admin account creation', () => {
  afterEach(cleanup)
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
})
