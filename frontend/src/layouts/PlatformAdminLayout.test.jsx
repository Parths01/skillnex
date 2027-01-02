// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import PlatformAdminLayout from './PlatformAdminLayout'
vi.mock('../context/auth-context', () => ({ useAuth: () => ({ userFullName: 'Adult administrator', signOut: vi.fn() }) }))
vi.mock('../context/theme-context', () => ({ useTheme: () => ({ theme: 'light', toggleTheme: vi.fn() }) }))

describe('Administrator navigation', () => {
  afterEach(cleanup)
  it('exposes classes and academic administration without duplicated analytics or notifications', () => {
    render(<MemoryRouter><PlatformAdminLayout><p>Admin dashboard</p></PlatformAdminLayout></MemoryRouter>)
    const menu = within(screen.getByRole('navigation', { name: 'Administrator navigation' }))
    expect(menu.getByRole('link', { name: 'Classes & rosters' })).toHaveAttribute('href', '/admin-classes')
    expect(menu.getByRole('link', { name: 'Subjects & enrollment' })).toHaveAttribute('href', '/subjects')
    expect(menu.queryByRole('link', { name: 'Analytics' })).not.toBeInTheDocument()
    expect(screen.getAllByRole('link', { name: 'Notifications' })).toHaveLength(1)
    expect(menu.queryByRole('link', { name: 'Assignments' })).not.toBeInTheDocument()
    expect(menu.queryByRole('link', { name: 'Announcements & Deadlines' })).not.toBeInTheDocument()
  })
})
