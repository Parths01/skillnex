// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { render, screen, cleanup, fireEvent } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import NotificationsPage from './NotificationsPage'
import { getNotifications, getUnreadCount, markAllNotificationsRead } from '../services/apiService'
vi.mock('../context/auth-context', () => ({ useAuth: () => ({ user: { id: 4 }, userRole: 'teacher' }) }))
vi.mock('../services/apiService', () => ({ getNotifications: vi.fn(), getUnreadCount: vi.fn(), markAllNotificationsRead: vi.fn(), markNotificationRead: vi.fn(), getNotificationRecipients: vi.fn(), createNotification: vi.fn() }))
vi.mock('react-hot-toast', () => ({ default: { success: vi.fn(), error: vi.fn() } }))
describe('Teacher notification inbox', () => {
  beforeEach(() => { vi.clearAllMocks(); getNotifications.mockResolvedValue({ data: [{ id: 1, title: 'First notification', isRead: false }], page: { totalPages: 2, totalElements: 21 } }); getUnreadCount.mockResolvedValue({ data: { unreadCount: 12 } }) })
  afterEach(cleanup)
  it('uses server counts across pages and does not expose admin broadcasting', async () => {
    render(<NotificationsPage />)
    expect(await screen.findByText('12 unread notifications')).toBeInTheDocument()
    expect(screen.getByText('21 notifications sent to your account')).toBeInTheDocument()
    expect(screen.queryByText('Compose announcement')).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Next' }))
    expect(await screen.findByText('Page 2 of 2')).toBeInTheDocument()
    expect(getNotifications).toHaveBeenLastCalledWith(4, { page: 1, size: 20 })
    markAllNotificationsRead.mockResolvedValue({})
    getUnreadCount.mockResolvedValue({ data: { unreadCount: 0 } })
    fireEvent.click(screen.getByRole('button', { name: 'Mark all read' }))
    expect(await screen.findByText('All caught up!')).toBeInTheDocument()
  })
  it('shows a load error without inventing an empty inbox', async () => {
    getNotifications.mockRejectedValueOnce(new Error('Unavailable'))
    render(<NotificationsPage />)
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not retrieve notifications')
  })
})
