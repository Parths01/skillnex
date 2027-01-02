// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import api from '../services/apiService'
import { AuthProvider } from './AuthContext'
import { useAuth } from './auth-context'

vi.mock('../services/apiService', () => ({
  default: { post: vi.fn() },
}))

function AuthProbe() {
  const { user, userRole, signIn, signOut, signUp } = useAuth()
  return (
    <div>
      <span data-testid="user">{user?.email || 'signed out'}</span>
      <span data-testid="role">{userRole || 'none'}</span>
      <button onClick={() => signIn('student@example.com', 'password8')}>Sign in</button>
      <button onClick={signOut}>Sign out</button>
      <button onClick={() => signUp('student@example.com', 'password8', 'Student', 'student', true)}>Register adult</button>
      <button onClick={() => signUp('student@example.com', 'password8', 'Student', 'student', false)}>Register unconfirmed</button>
    </div>
  )
}

describe('AuthProvider', () => {
  afterEach(cleanup)
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('stores normalized login data and clears it on logout', async () => {
    api.post.mockResolvedValue({
      data: {
        token: 'jwt-token',
        userId: 7,
        email: 'student@example.com',
        fullName: 'Student',
        role: 'student_self',
      },
    })
    render(<AuthProvider><AuthProbe /></AuthProvider>)

    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('student@example.com'))
    expect(screen.getByTestId('role')).toHaveTextContent('student')
    expect(localStorage.getItem('skillnex_token')).toBe('jwt-token')
    expect(JSON.parse(localStorage.getItem('skillnex_user'))).toMatchObject({
      id: 7,
      role: 'student',
    })

    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))

    expect(screen.getByTestId('user')).toHaveTextContent('signed out')
    expect(localStorage.getItem('skillnex_token')).toBeNull()
    expect(localStorage.getItem('skillnex_user')).toBeNull()
  })


  it('forwards an explicit adulthood confirmation and blocks an unconfirmed signup', async () => {
    api.post.mockResolvedValue({ data: { token: 'jwt-token', userId: 7, email: 'student@example.com', role: 'student' } })
    render(<AuthProvider><AuthProbe /></AuthProvider>)
    fireEvent.click(screen.getByRole('button', { name: 'Register unconfirmed' }))
    expect(api.post).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Register adult' }))
    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/api/auth/register', {
      email: 'student@example.com', password: 'password8', fullName: 'Student', role: 'student', ageConfirmed: true,
    }))
  })

  it('returns the server message for failed authentication', async () => {
    api.post.mockRejectedValue({
      response: { data: { message: 'Invalid email or password' } },
    })
    render(<AuthProvider><AuthProbe /></AuthProvider>)

    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/api/auth/login', {
      email: 'student@example.com',
      password: 'password8',
    }))
    expect(screen.getByTestId('user')).toHaveTextContent('signed out')
  })
})
