import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' },
})

// Attach JWT token from localStorage to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('skillnex_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Handle 401 — clear session and redirect to login
api.interceptors.response.use(
  (res) => {
    if (res.data && Array.isArray(res.data.content)) {
      const { content, number, size, totalElements, totalPages, first, last } = res.data
      res.data = content
      res.page = { number, size, totalElements, totalPages, first, last }
    }
    return res
  },
  (err) => {
    if (err.response?.status === 401 && !['/api/auth/login', '/api/auth/register'].includes(err.config?.url)) {
      localStorage.removeItem('skillnex_token')
      localStorage.removeItem('skillnex_user')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export default api

// ─── AI Notes ──────────────────────────────────────────────
export const generateNotes     = (data) => api.post('/api/ai/notes/generate', data)
export const simplifyNotes     = (data) => api.post('/api/ai/notes/simplify', data)
export const expandNotes       = (data) => api.post('/api/ai/notes/expand', data)
export const summarizeNotes    = (data) => api.post('/api/ai/notes/summarize', data)
export const practiceQuestions = (data) => api.post('/api/ai/notes/questions', data)

// ─── AI Assistant ───────────────────────────────────────────
export const sendChat = (data) => api.post('/api/ai/assistant/chat', data)

// ─── Doubts ────────────────────────────────────────────────
export const submitDoubt = (data) => api.post('/api/doubts', data)
export const getDoubt    = (id)   => api.get(`/api/doubts/${id}`)
export const getMyDoubts = (uid)  => api.get(`/api/doubts/student/${uid}`)
export const solveDoubtWithAI = (id) => api.put(`/api/doubts/${id}/ai-solve`)

// ─── Subjects ──────────────────────────────────────────────
export const getSubjects = ()   => api.get('/api/subjects')
export const getSubject  = (id) => api.get(`/api/subjects/${id}`)
export const getTopics   = (id) => api.get(`/api/subjects/${id}/topics`)
export const getSubjectMaterials = (id) => api.get(`/api/subjects/${id}/materials`)
export const getSubjectMaterialContent = (subjectId, materialId) => api.get(`/api/subjects/${subjectId}/materials/${materialId}/content`)
export const uploadSubjectMaterial = (id, formData) => api.post(`/api/subjects/${id}/materials`, formData, {
  headers: { 'Content-Type': 'multipart/form-data' },
})

// ─── Exams ─────────────────────────────────────────────────
export const getExams           = (params)    => api.get('/api/exams', { params })
export const getExamsBySubject  = (sid, params) => api.get(`/api/exams/subject/${sid}`, { params })
export const getExamQuestions   = (examId, params) => api.get(`/api/exams/${examId}/questions`, { params })
export const getPracticeQuestions = (subjectId, params) => api.get(`/api/questions/subject/${subjectId}/practice`, { params })
export const startExamAttempt   = (examId) => api.post(`/api/exams/${examId}/start`)
export const submitExamAttempt  = (attemptId, answers) => api.post(`/api/exams/attempts/${attemptId}/submit`, answers)
export const getExamAttemptResult = (attemptId) => api.get(`/api/exams/attempts/${attemptId}/result`)
export const getMyExamAttempts  = (studentId, params) => api.get(`/api/exams/student/${studentId}/attempts`, { params })
export const getTeacherExamResults = (teacherId, params) => api.get(`/api/exams/teacher/${teacherId}/results`, { params })

// ─── Quizzes ───────────────────────────────────────────────
export const getQuizzes         = (tid)        => api.get(`/api/quizzes/topic/${tid}`)
export const getQuizQuestions   = (quizId)     => api.get(`/api/quizzes/${quizId}/questions`)
export const submitQuiz         = (quizId, data) => api.post(`/api/quizzes/${quizId}/submit`, data)

// ─── Notifications ─────────────────────────────────────────
export const getNotifications   = (userId, params) => api.get(`/api/notifications/${userId}`, { params })
export const getUnreadCount     = (userId)    => api.get(`/api/notifications/${userId}/unread-count`)
export const markNotificationRead    = (id)   => api.put(`/api/notifications/${id}/read`)
export const markAllNotificationsRead = (userId) => api.put(`/api/notifications/user/${userId}/read-all`)
export const getNotificationRecipients = () => api.get('/api/notifications/recipients')
export const createNotification = (data) => api.post('/api/notifications', data)

// ─── Progress ──────────────────────────────────────────────
export const getProgressOverview = (studentId) => api.get(`/api/progress/student/${studentId}/overview`)
export const markTopicComplete   = (topicId, data) => api.post(`/api/progress/topic/${topicId}/complete`, data)

// ─── Classes ───────────────────────────────────────────────
export const getClasses     = ()         => api.get('/api/classes')
export const createClass    = (data)      => api.post('/api/classes', data)
export const enrollStudent  = (classId, data) => api.post('/api/classes/enroll', { ...data, classId })
export const getClassStudents = (classId) => api.get(`/api/classes/${classId}/students`)

// ─── Proctoring ────────────────────────────────────────────
export const logProctoringEvent = (data) => api.post('/api/proctor/event', data)
