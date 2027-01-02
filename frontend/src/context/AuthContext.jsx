import { useState } from 'react'
import { AuthContext } from './auth-context'
import api from '../services/apiService'

function normalizeRole(role) {
  if (role === 'platform_admin' || role === 'school_admin') return 'admin'
  if (role === 'student_self' || role === 'student_school') return 'student'
  return role
}

function readStoredUser() {
  const token = localStorage.getItem('skillnex_token')
  const userData = localStorage.getItem('skillnex_user')
  if (!token || !userData) return null

  try {
    const parsed = JSON.parse(userData)
    return { ...parsed, role: normalizeRole(parsed.role) }
  } catch {
    localStorage.removeItem('skillnex_token')
    localStorage.removeItem('skillnex_user')
    return null
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readStoredUser)
  const loading = false

  const signUp = async (email, password, fullName, role, ageConfirmed) => {
    if (ageConfirmed !== true) return { data: null, error: { message: "Please confirm you are at least 18 years old." } }
    try {
      const { data } = await api.post('/api/auth/register', { email, password, fullName, role, ageConfirmed })
      const normalized = { ...data, id: data.id || data.userId, role: normalizeRole(data.role) }
      localStorage.setItem('skillnex_token', normalized.token)
      localStorage.setItem('skillnex_user', JSON.stringify(normalized))
      setUser(normalized)
      return { data: normalized, error: null }
    } catch (err) {
      const msg = err.response?.data?.message || err.response?.data?.error || 'Registration failed'
      return { data: null, error: { message: msg } }
    }
  }

  const signIn = async (email, password) => {
    try {
      const { data } = await api.post('/api/auth/login', { email, password })
      const normalized = { ...data, id: data.id || data.userId, role: normalizeRole(data.role) }
      localStorage.setItem('skillnex_token', normalized.token)
      localStorage.setItem('skillnex_user', JSON.stringify(normalized))
      setUser(normalized)
      return { data: normalized, error: null }
    } catch (err) {
      const msg = err.response?.data?.message || err.response?.data?.error || 'Login failed'
      return { data: null, error: { message: msg } }
    }
  }

  const signOut = () => {
    localStorage.removeItem('skillnex_token')
    localStorage.removeItem('skillnex_user')
    setUser(null)
  }

  const userRole     = user?.role || null
  const userFullName = user?.fullName || user?.email || ''

  return (
    <AuthContext.Provider value={{ user, loading, signUp, signIn, signOut, userRole, userFullName }}>
      {children}
    </AuthContext.Provider>
  )
}
