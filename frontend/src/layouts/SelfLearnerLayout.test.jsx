// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import SelfLearnerLayout from './SelfLearnerLayout'

vi.mock('../context/auth-context', () => ({
  useAuth: () => ({ userFullName: 'Adult Learner', signOut: vi.fn() }),
}))
vi.mock('../context/theme-context', () => ({
  useTheme: () => ({ theme: 'light', toggleTheme: vi.fn() }),
}))

describe('Student navigation', () => {
  afterEach(cleanup)

  it('prioritizes the Study Library and preserves distinct course resources and utility routes', () => {
    render(<MemoryRouter initialEntries={['/dashboard']}><SelfLearnerLayout><p>Student dashboard</p></SelfLearnerLayout></MemoryRouter>)
    const menu = within(screen.getByRole('navigation', { name: 'Student navigation' }))
    const expected = {
      'Dashboard': '/dashboard', 'Study Library': '/curriculum', 'AI Chat': '/assistant',
      'Course Subjects': '/my-learning', 'Subject Notes': '/subjects',
      'Shared Materials': '/student/materials', 'Announcements & Deadlines': '/announcements', 'Assignments': '/assignments',
      'Doubts & Teacher Help': '/doubts', 'Exams': '/exams', 'My Progress': '/progress',
      'Profile': '/profile',
    }
    for (const [name, path] of Object.entries(expected)) {
      expect(menu.getByRole('link', { name })).toHaveAttribute('href', path)
    }
    expect(menu.getAllByRole('link').slice(0, 3).map(link => link.textContent)).toEqual(['Dashboard', 'Study Library', 'AI Chat'])
    expect(screen.getAllByRole('link', { name: 'Notifications' })).toHaveLength(1)
    expect(screen.getByRole('link', { name: 'Notifications' })).toHaveAttribute('href', '/notifications')
    const mobile = within(screen.getByRole('navigation', { name: 'Quick navigation' }))
    expect(mobile.getAllByRole('link').map(link => link.getAttribute('href'))).toEqual(['/dashboard','/curriculum','/assistant','/exams','/progress'])
  })
})
