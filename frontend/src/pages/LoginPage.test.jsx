// Runtime validation coverage for: login form behavior
// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import toast from 'react-hot-toast'
import LoginPage from './LoginPage'
import { useAuth } from '../context/auth-context'

vi.mock('../context/auth-context', () => ({ useAuth: vi.fn() }))
vi.mock('react-hot-toast', () => ({
  default: { error: vi.fn(), success: vi.fn() },
}))

function renderLogin(signIn) {
  useAuth.mockReturnValue({ signIn })
  return render(
    <MemoryRouter initialEntries={['/login']}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/dashboard" element={<p>Dashboard ready</p>} />
      </Routes>
    </MemoryRouter>
  )
}

describe('LoginPage', () => {
  beforeEach(() => vi.clearAllMocks())

  it('submits labelled credentials and navigates after successful sign-in', async () => {
    const signIn = vi.fn().mockResolvedValue({ error: null })
    renderLogin(signIn)

    const email = screen.getByRole('textbox', { name: 'Email' })
    const password = screen.getByLabelText('Password')
    fireEvent.change(email, { target: { value: 'student@example.com' } })
    fireEvent.change(password, { target: { value: 'strong-password' } })
    fireEvent.submit(screen.getByRole('button', { name: /sign in/i }).closest('form'))

    expect(signIn).toHaveBeenCalledWith('student@example.com', 'strong-password')
    expect(await screen.findByText('Dashboard ready')).toBeInTheDocument()
    expect(toast.success).toHaveBeenCalledWith('Welcome back!')
  })

  it('shows pending state and reports a failed sign-in', async () => {
    let finishSignIn
    const signIn = vi.fn(() => new Promise(resolve => { finishSignIn = resolve }))
    renderLogin(signIn)

    fireEvent.change(screen.getByRole('textbox', { name: 'Email' }), {
      target: { value: 'student@example.com' },
    })
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'wrong-password' },
    })
    fireEvent.submit(screen.getByRole('button', { name: /sign in/i }).closest('form'))

    const submit = screen.getByRole('button', { name: 'Signing in…' })
    expect(submit).toBeDisabled()
    finishSignIn({ error: { message: 'Invalid email or password' } })

    await waitFor(() => expect(toast.error).toHaveBeenCalledWith('Invalid email or password'))
    expect(submit).toBeEnabled()
  })
})
