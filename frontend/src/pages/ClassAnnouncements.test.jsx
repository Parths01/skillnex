// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../context/auth-context'
import { getAnnouncementClasses, getClassAnnouncements, publishClassAnnouncement, withdrawClassAnnouncement } from '../services/classAnnouncementsApi'
import ClassAnnouncements from './ClassAnnouncements'

vi.mock('../context/auth-context', () => ({ useAuth: vi.fn() }))
vi.mock('../services/classAnnouncementsApi', () => ({
  getAnnouncementClasses: vi.fn(), getClassAnnouncements: vi.fn(),
  publishClassAnnouncement: vi.fn(), withdrawClassAnnouncement: vi.fn(),
}))
const notice = {
  id: 22, classId: 7, className: 'Synthetic class', title: 'Revision meeting',
  body: 'Review chapter notes.', dueDate: '2030-01-05', deadlineStatus: 'DUE_TODAY',
  daysUntilDue: 0, publishedAt: '2030-01-05T04:00:00Z', canWithdraw: true,
}
const result = items => ({ content: items, totalElements: items.length, totalPages: 1 })

describe('Class announcement feed', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getAnnouncementClasses.mockResolvedValue([{ id: 7, name: 'Synthetic class' }])
    getClassAnnouncements.mockResolvedValue(result([]))
  })
  afterEach(() => { cleanup(); vi.restoreAllMocks(); vi.unstubAllGlobals() })

  it('shows learner-only enrolled notices and genuine server deadline labels', async () => {
    useAuth.mockReturnValue({ user: { id: 2, role: 'student' }, userRole: 'student' })
    getClassAnnouncements.mockResolvedValueOnce(result([{ ...notice, canWithdraw: false }]))
    render(<ClassAnnouncements />)
    expect(await screen.findByRole('heading', { name: 'Revision meeting' }, { timeout: 5000 })).toBeInTheDocument()
    expect(screen.getByText('Due today')).toBeInTheDocument()
    expect(screen.getByText(/No email or SMS is sent/i)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'New announcement' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Withdraw announcement' })).not.toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Filter announcements by class'), { target: { value: '7' } })
    await waitFor(() => expect(getClassAnnouncements).toHaveBeenCalledWith({ classId: '7', page: 0, size: 20 }))
  }, 15000)

  it('publishes with the same idempotency key on an uncertain retry and confirms withdrawal', async () => {
    useAuth.mockReturnValue({ user: { id: 1, role: 'teacher' }, userRole: 'teacher' })
    vi.stubGlobal('crypto', { randomUUID: vi.fn(() => 'aaaaaaaa-aaaa-4aaa-aaaa-aaaaaaaaaaaa') })
    publishClassAnnouncement.mockRejectedValueOnce(new Error('Network unavailable')).mockResolvedValueOnce({ data: notice })
    render(<ClassAnnouncements />)
    await waitFor(() => expect(screen.getByRole('button', { name: 'New announcement' })).toBeEnabled())
    fireEvent.click(screen.getByRole('button', { name: 'New announcement' }))
    fireEvent.change(screen.getByRole('combobox', { name: 'Class *', exact: true }), { target: { value: '7' } })
    expect(screen.getByLabelText('Due date (optional, IST)', { exact: true })).toHaveAccessibleDescription('Deadline states appear on the announcement; no reminders are sent externally.')
    fireEvent.change(screen.getByRole('textbox', { name: 'Title *', exact: true }), { target: { value: 'Revision meeting' } })
    fireEvent.change(screen.getByRole('textbox', { name: 'Message *', exact: true }), { target: { value: 'Review chapter notes.' } })
    fireEvent.click(screen.getByRole('button', { name: 'Publish announcement' }))
    expect(await screen.findByText(/Could not confirm publication/)).toBeInTheDocument()
    getClassAnnouncements.mockResolvedValue(result([notice]))
    fireEvent.click(screen.getByRole('button', { name: 'Publish announcement' }))
    expect(await screen.findByText('Announcement published in the class feed.')).toBeInTheDocument()
    expect(publishClassAnnouncement).toHaveBeenCalledTimes(2)
    expect(publishClassAnnouncement.mock.calls[0][0]).toEqual(publishClassAnnouncement.mock.calls[1][0])
    expect(publishClassAnnouncement.mock.calls[0][0].requestId).toBe('aaaaaaaa-aaaa-4aaa-aaaa-aaaaaaaaaaaa')

    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    fireEvent.click(await screen.findByRole('button', { name: 'Withdraw announcement' }))
    expect(withdrawClassAnnouncement).not.toHaveBeenCalled()
    confirm.mockReturnValue(true)
    withdrawClassAnnouncement.mockResolvedValueOnce({ data: { ...notice, withdrawnAt: '2030-01-05T06:00:00Z', canWithdraw: false } })
    getClassAnnouncements.mockResolvedValue(result([{ ...notice, withdrawnAt: '2030-01-05T06:00:00Z', canWithdraw: false }]))
    fireEvent.click(screen.getByRole('button', { name: 'Withdraw announcement' }))
    expect(await screen.findByText('Announcement withdrawn from the class feed.')).toBeInTheDocument()
    expect(withdrawClassAnnouncement).toHaveBeenCalledWith(22)
    expect(await screen.findByText('Withdrawn')).toBeInTheDocument()
  }, 15000)

  it('does not display an empty feed as success when the API fails', async () => {
    useAuth.mockReturnValue({ user: { id: 2, role: 'student' }, userRole: 'student' })
    getClassAnnouncements.mockRejectedValueOnce(new Error('Unavailable'))
    render(<ClassAnnouncements />)
    expect(await screen.findByRole('heading', { name: 'Announcements are unavailable' })).toBeInTheDocument()
    expect(screen.queryByText('No announcements yet')).not.toBeInTheDocument()
  }, 10000)
})
