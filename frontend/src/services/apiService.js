import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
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
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('skillnex_token')
      localStorage.removeItem('skillnex_user')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export default api

// ─── AI Notes ──────────────────────────────────────────────
export const generateNotes      = (data) => api.post('/api/ai/notes/generate', data)
export const simplifyNotes      = (data) => api.post('/api/ai/notes/simplify', data)
export const expandNotes        = (data) => api.post('/api/ai/notes/expand', data)
export const summarizeNotes     = (data) => api.post('/api/ai/notes/summarize', data)
export const practiceQuestions  = (data) => api.post('/api/ai/notes/questions', data)

// ─── AI Assistant ───────────────────────────────────────────
export const sendChat = (data) => api.post('/api/ai/assistant/chat', data)

// ─── Doubts ────────────────────────────────────────────────
export const submitDoubt = (data) => api.post('/api/doubts', data)
export const getDoubt    = (id)   => api.get(`/api/doubts/${id}`)
export const getMyDoubts = (uid)  => api.get(`/api/doubts/student/${uid}`)

// ─── Subjects ──────────────────────────────────────────────
export const getSubjects = ()   => api.get('/api/subjects')
export const getSubject  = (id) => api.get(`/api/subjects/${id}`)
export const getTopics   = (id) => api.get(`/api/subjects/${id}/topics`)

// ─── Schools ───────────────────────────────────────────────
export const getSchools     = ()     => api.get('/api/schools')
export const registerSchool = (data) => api.post('/api/schools', data)

// ─── Exams & Quizzes ───────────────────────────────────────
export const getExams   = (sid) => api.get(`/api/exams/subject/${sid}`)
export const getQuizzes = (tid) => api.get(`/api/quizzes/topic/${tid}`)
