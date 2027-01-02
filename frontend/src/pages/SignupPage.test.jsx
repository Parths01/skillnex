// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import toast from 'react-hot-toast'
import SignupPage from './SignupPage'
import { useAuth } from '../context/auth-context'

vi.mock('../context/auth-context', () => ({ useAuth: vi.fn() }))
vi.mock('react-hot-toast', () => ({
  default: { error: vi.fn(), success: vi.fn() },
}))

function renderSignup(signUp) {
  useAuth.mockReturnValue({ signUp })
  return render(
    <MemoryRouter initialEntries={['/signup']}>
      <Routes>
        <Route path="/signup" element={<SignupPage />} />
        <Route path="/dashboard" element={<p>Dashboard ready</p>} />
      </Routes>
    </MemoryRouter>
  )
}

function fillSignup(password) {
  fireEvent.change(screen.getByLabelText('Full Name'), { target: { value: 'New Student' } })
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'new@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: password } })
}

describe('SignupPage', () => {
  afterEach(cleanup)
  beforeEach(() => vi.clearAllMocks())

  it('shows and hides the password without changing it or submitting the form', () => {
    const signUp = vi.fn()
    renderSignup(signUp)
    const field = screen.getByLabelText('Password', { exact: true })
    expect(field).toHaveAttribute('type', 'password')
    expect(field).toHaveAttribute('autocomplete', 'new-password')
    fireEvent.change(field, { target: { value: 'visibility-check' } })
    const show = screen.getByRole('button', { name: 'Show password' })
    expect(show).toHaveAttribute('type', 'button')
    fireEvent.click(show)
    expect(field).toHaveAttribute('type', 'text')
    expect(field).toHaveValue('visibility-check')
    const hide = screen.getByRole('button', { name: 'Hide password' })
    expect(hide).toHaveAttribute('aria-controls', field.id)
    fireEvent.click(hide)
    expect(field).toHaveAttribute('type', 'password')
    expect(field).toHaveValue('visibility-check')
    expect(signUp).not.toHaveBeenCalled()
  })

  it('rejects passwords shorter than the backend minimum', () => {
    const signUp = vi.fn()
    renderSignup(signUp)
    fillSignup('short7')
    fireEvent.submit(screen.getByRole('button', { name: /create account/i }).closest('form'))

    expect(toast.error).toHaveBeenCalledWith('Password must be at least 8 characters')
    expect(signUp).not.toHaveBeenCalled()
  })

  it('rejects passwords longer than the backend maximum', () => {
    const signUp = vi.fn()
    renderSignup(signUp)
    fillSignup('x'.repeat(73))
    fireEvent.submit(screen.getByRole('button', { name: /create account/i }).closest('form'))

    expect(toast.error).toHaveBeenCalledWith('Password must be 72 characters or fewer')
    expect(signUp).not.toHaveBeenCalled()
  })

  it('requires an explicit unchecked-by-default adulthood confirmation', () => {
    const signUp = vi.fn()
    renderSignup(signUp)
    fillSignup('password8')
    const confirmation = screen.getByRole('checkbox', { name: /18 years of age or older/i })
    expect(confirmation).not.toBeChecked()
    expect(confirmation).toBeRequired()
    expect(screen.queryByLabelText('AI privacy notice')).not.toBeInTheDocument()
    expect(screen.queryByText('I am a…')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /student/i })).not.toBeInTheDocument()
    fireEvent.submit(screen.getByRole('button', { name: /create account/i }).closest('form'))
    expect(toast.error).toHaveBeenCalledWith('Please confirm you are at least 18 years old.')
    expect(signUp).not.toHaveBeenCalled()
  })

  it('registers a valid account and navigates to the dashboard', async () => {
    const signUp = vi.fn().mockResolvedValue({ error: null })
    renderSignup(signUp)
    fillSignup('password8')
    fireEvent.click(screen.getByRole('checkbox', { name: /18 years of age or older/i }))
    fireEvent.submit(screen.getByRole('button', { name: /create account/i }).closest('form'))

    expect(signUp).toHaveBeenCalledWith('new@example.com', 'password8', 'New Student', 'student', true)
    expect(await screen.findByText('Dashboard ready')).toBeInTheDocument()
    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Welcome to Skillnex!'))
  })
})
