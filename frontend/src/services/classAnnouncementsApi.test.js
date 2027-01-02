import { describe, expect, it, vi } from 'vitest'
import api from './apiService'
import { getClassAnnouncements } from './classAnnouncementsApi'

vi.mock('./apiService', () => ({ default: { get: vi.fn() } }))

describe('Announcement API', () => {
  it('preserves metadata from actual intercepted pagination and rejects malformed content', async () => {
    api.get.mockResolvedValueOnce({ data: [{ id: 1 }], page: { number: 1, totalPages: 2, totalElements: 21 } })
    expect(await getClassAnnouncements({ classId: '7', page: 1 })).toEqual({ content: [{ id: 1 }], number: 1, totalPages: 2, totalElements: 21 })
    expect(api.get).toHaveBeenCalledWith('/api/class-announcements', { params: { classId: 7, page: 1, size: 20 } })
    api.get.mockResolvedValueOnce({ data: { unexpected: 'content' } })
    await expect(getClassAnnouncements()).rejects.toThrow('Invalid announcement list response')
  })
})
