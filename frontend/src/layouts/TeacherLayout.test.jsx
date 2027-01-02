// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import TeacherLayout from './TeacherLayout'

vi.mock('../context/auth-context', () => ({
  useAuth: () => ({ userFullName: 'Adult Teacher', signOut: vi.fn() }),
}))
vi.mock('../context/theme-context', () => ({
  useTheme: () => ({ theme: 'light', toggleTheme: vi.fn() }),
}))

describe('Teacher navigation', () => {
  afterEach(cleanup)

  it('keeps teaching, class rosters, assessments, analytics and learner support accessible with one notification link', () => {
    render(<MemoryRouter initialEntries={['/dashboard']}><TeacherLayout><p>Teaching dashboard</p></TeacherLayout></MemoryRouter>)
    const menu = within(screen.getByRole('navigation', { name: 'Teacher navigation' }))
    const expected = {
      'Dashboard': '/dashboard', 'My Subjects': '/subjects', 'My Classes & Rosters': '/classes',
      'Study Library': '/curriculum', 'Question Bank': '/question-bank', 'Exams': '/exams',
      'Lesson Planner': '/planner', 'Shared Materials': '/teacher/materials', 'Assignments': '/assignments', 'Announcements & Deadlines': '/announcements',
      'Student Analytics': '/analytics', 'Student Doubts': '/doubts', 'AI Study Workspace': '/assistant',
    }
    for (const [name, path] of Object.entries(expected)) {
      expect(menu.getByRole('link', { name })).toHaveAttribute('href', path)
    }
    expect(screen.getAllByRole('link', { name: 'Notifications' })).toHaveLength(1)
    expect(screen.getByRole('link', { name: 'Notifications' })).toHaveAttribute('href', '/notifications')
    expect(screen.getByRole('button', { name: 'Toggle theme' })).toBeInTheDocument()
    const mobile = within(screen.getByRole('navigation', { name: 'Teacher quick navigation' }))
    expect(mobile.getAllByRole('link').map(link => link.getAttribute('href'))).toEqual(['/dashboard', '/subjects', '/classes', '/exams', '/doubts'])
    fireEvent.click(screen.getByRole('button', { name: 'Open navigation' }))
    expect(screen.getByRole('button', { name: 'Close navigation' })).toHaveAttribute('aria-expanded', 'true')
    fireEvent.click(menu.getByRole('link', { name: 'My Subjects' }))
    expect(screen.getByRole('button', { name: 'Open navigation' })).toHaveAttribute('aria-expanded', 'false')
  })
})
