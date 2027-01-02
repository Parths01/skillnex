import api from './apiService'

export const listAssignments = (page = 0) => api.get('/api/assignments', { params: { page, size: 30 } })
export const getAssignment = id => api.get('/api/assignments/' + id)
export const createAssignment = body => api.post('/api/assignments', body)
export const editAssignment = (id, body) => api.put('/api/assignments/' + id, body)
export const publishAssignment = id => api.post('/api/assignments/' + id + '/publish')
export const submitAssignment = (id, text) => api.post('/api/assignments/' + id + '/submit', { text })
export const listAssignmentSubmissions = (id, page = 0) => api.get('/api/assignments/' + id + '/submissions', { params: { page, size: 30 } })
export const gradeAssignment = (id, submissionId, body) => api.put('/api/assignments/' + id + '/submissions/' + submissionId + '/grade', body)
