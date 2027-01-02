import api from './apiService'

export const getAnnouncementClasses = async () => {
  const { data } = await api.get('/api/class-announcements/classes')
  if (!Array.isArray(data)) throw new Error('Invalid announcement classes response')
  return data
}

export const getClassAnnouncements = async ({ classId = '', page = 0, size = 20 } = {}) => {
  const params = { page, size }
  if (classId) params.classId = Number(classId)
  const response = await api.get('/api/class-announcements', { params })
  const normalized = Array.isArray(response.data)
    ? { ...response.page, content: response.data }
    : response.data
  if (!Array.isArray(normalized?.content)) throw new Error('Invalid announcement list response')
  return normalized
}

export const publishClassAnnouncement = payload => api.post('/api/class-announcements', payload)
export const withdrawClassAnnouncement = id => api.put(`/api/class-announcements/${encodeURIComponent(id)}/withdraw`)
