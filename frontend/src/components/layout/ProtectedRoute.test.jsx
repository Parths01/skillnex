// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import toast from 'react-hot-toast'
import ProtectedRoute from './ProtectedRoute'
import { useAuth } from '../../context/auth-context'

vi.mock('../../context/auth-context', () => ({ useAuth: vi.fn() }))
vi.mock('react-hot-toast', () => ({
  default: { error: vi.fn() },
}))

function renderProtectedRoute({ user, userRole, loading = false, allowedRoles = ['admin'] }) {
  useAuth.mockReturnValue({ user, userRole, loading })
  return render(
    <MemoryRouter initialEntries={['/protected']}>
      <Routes>
        <Route
          path="/protected"
          element={<ProtectedRoute allowedRoles={allowedRoles}><p>Protected content</p></ProtectedRoute>}
        />
        <Route path="/login" element={<p>Login page</p>} />
        <Route path="/dashboard" element={<p>Dashboard page</p>} />
      </Routes>
    </MemoryRouter>
  )
}

describe('ProtectedRoute', () => {
  afterEach(cleanup)
  beforeEach(() => vi.clearAllMocks())

  it('shows the authentication state while loading', () => {
    renderProtectedRoute({ user: null, userRole: null, loading: true })

    expect(screen.getByText('Verifying authentication…')).toBeInTheDocument()
  })

  it('redirects unauthenticated users to login', () => {
    renderProtectedRoute({ user: null, userRole: null })

    expect(screen.getByText('Login page')).toBeInTheDocument()
  })

  it('redirects users with an unapproved role to the dashboard and notifies once', async () => {
    renderProtectedRoute({ user: { id: 2 }, userRole: 'student' })

    expect(screen.getByText('Dashboard page')).toBeInTheDocument()
    await waitFor(() => expect(toast.error).toHaveBeenCalledTimes(1))
    expect(toast.error).toHaveBeenCalledWith(expect.stringContaining('student'))
  })

  it('renders authorized children', () => {
    renderProtectedRoute({ user: { id: 1 }, userRole: 'admin' })

    expect(screen.getByText('Protected content')).toBeInTheDocument()
  })
})
