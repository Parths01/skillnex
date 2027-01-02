// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'

const actor = vi.hoisted(() => ({ role: 'teacher' }))
vi.mock('./context/AuthContext', () => ({ AuthProvider: ({ children }) => children }))
vi.mock('./context/auth-context', () => ({ useAuth: () => ({
  user: { id: 1, role: actor.role }, userRole: actor.role, userFullName: 'Synthetic Adult', loading: false, signOut: vi.fn(),
}) }))
vi.mock('./context/ThemeContext', () => ({ ThemeProvider: ({ children }) => children }))
vi.mock('./context/theme-context', () => ({ useTheme: () => ({ theme: 'light', toggleTheme: vi.fn() }) }))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn() }, Toaster: () => null }))
vi.mock('./pages/teacher/TeacherPlanner', () => ({ default: () => <h1>Teacher planner route</h1> }))
vi.mock('./pages/teacher/TeacherMaterials', () => ({ default: () => <h1>Teacher materials route</h1> }))
vi.mock('./pages/student-self/StudentMaterials', () => ({ default: () => <h1>Student materials route</h1> }))
vi.mock('./pages/teacher/TeacherAssignments', () => ({ default: () => <h1>Teacher assignments route</h1> }))
vi.mock('./pages/student-self/StudentAssignments', () => ({ default: () => <h1>Student assignments route</h1> }))
vi.mock('./pages/ClassAnnouncements', () => ({ default: () => <h1>{actor.role} announcements route</h1> }))
vi.mock('./pages/platform-admin/AdminClasses', () => ({ default: () => <h1>Admin classes route</h1> }))
vi.mock('./pages/student-self/SelfDashboard', () => ({ default: () => <h1>Student dashboard route</h1> }))
vi.mock('./pages/teacher/TeacherDashboard', () => ({ default: () => <h1>Teacher dashboard route</h1> }))
vi.mock('./pages/platform-admin/PlatformDashboard', () => ({ default: () => <h1>Admin dashboard route</h1> }))

function display(role, path) {
  actor.role = role
  window.history.replaceState({}, '', path)
  render(<App />)
}

describe('Integrated classroom and administration routes', () => {
  afterEach(cleanup)
  it.each([
    ['teacher', '/planner', 'Teacher planner route'],
    ['teacher', '/teacher/materials', 'Teacher materials route'],
    ['student', '/student/materials', 'Student materials route'],
    ['teacher', '/assignments', 'Teacher assignments route'],
    ['student', '/assignments', 'Student assignments route'],
    ['teacher', '/announcements', 'teacher announcements route'],
    ['student', '/announcements', 'student announcements route'],
    ['admin', '/admin-classes', 'Admin classes route'],
    ['admin', '/platform-analytics', 'Admin dashboard route'],
  ])('%s may access %s', async (role, path, heading) => {
    display(role, path)
    expect(await screen.findByRole('heading', { name: heading }, { timeout: 7000 })).toBeInTheDocument()
  }, 15000)

  it.each([
    ['student', '/planner', 'Student dashboard route'],
    ['student', '/teacher/materials', 'Student dashboard route'],
    ['teacher', '/student/materials', 'Teacher dashboard route'],
    ['teacher', '/admin-classes', 'Teacher dashboard route'],
    ['admin', '/assignments', 'Admin dashboard route'],
    ['admin', '/announcements', 'Admin dashboard route'],
  ])('%s cannot open restricted %s', async (role, path, heading) => {
    display(role, path)
    expect(await screen.findByRole('heading', { name: heading }, { timeout: 7000 })).toBeInTheDocument()
  }, 15000)
})
