// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import SubjectPage from './SubjectPage'
import { useAuth } from '../context/auth-context'
import api, { getSubject, getTopics, getSubjectMaterials, getSubjectMaterialContent, getPracticeQuestions, getQuizzes, getProgressOverview, markTopicComplete, generateNotes } from '../services/apiService'

vi.mock('../context/auth-context', () => ({ useAuth: vi.fn() }))
vi.mock('../services/apiService', () => ({
  default: { post: vi.fn(), put: vi.fn(), delete: vi.fn() }, getSubject: vi.fn(), getTopics: vi.fn(), getQuizzes: vi.fn(),
  getPracticeQuestions: vi.fn(), getProgressOverview: vi.fn(), generateNotes: vi.fn(), simplifyNotes: vi.fn(), expandNotes: vi.fn(),
  summarizeNotes: vi.fn(), markTopicComplete: vi.fn(), getSubjectMaterials: vi.fn(),
  getSubjectMaterialContent: vi.fn(), uploadSubjectMaterial: vi.fn(),
}))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn(), success: vi.fn() } }))

function renderSubject(role, id) {
  useAuth.mockReturnValue({ user: { role, id } })
  render(<MemoryRouter initialEntries={['/subjects/10']}><Routes><Route path="/subjects/:id" element={<SubjectPage />} /></Routes></MemoryRouter>)
}

describe('Academic topic management', () => {
  afterEach(cleanup)
  beforeEach(() => {
    vi.clearAllMocks()
    getSubject.mockResolvedValue({ data: { id: 10, name: 'Algorithms', teacherId: 2 } })
    getTopics.mockResolvedValue({ data: [] })
    getSubjectMaterials.mockResolvedValue({ data: [] })
    getPracticeQuestions.mockResolvedValue({ data: [] })
    getQuizzes.mockResolvedValue({ data: [] })
    getProgressOverview.mockResolvedValue({ data: { completedTopicIds: [] } })
  })
  it('lets the assigned teacher add and immediately select the first topic', async () => {
    api.post.mockResolvedValue({ data: { id: 5, title: 'Arrays', description: 'Basics', orderIndex: 0 } })
    renderSubject('teacher', 2)
    fireEvent.change(await screen.findByLabelText('Topic title'), { target: { value: 'Arrays' } })
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'Basics' } })
    fireEvent.click(screen.getByRole('button', { name: 'Create topic' }))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Arrays' })).toHaveClass('active'))
    expect(api.post).toHaveBeenCalledWith('/api/subjects/10/topics', { title: 'Arrays', description: 'Basics', orderIndex: 0 })
  })
  it('keeps management hidden from a non-owner teacher', async () => {
    renderSubject('teacher', 3)
    await screen.findByText('No topics added yet.')
    expect(screen.queryByRole('button', { name: 'Create topic' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Upload PDF' })).not.toBeInTheDocument()
    expect(getSubjectMaterials).not.toHaveBeenCalled()
  })
  it('lets a student mark a topic done once, then shows a disabled Completed button', async () => {
    getTopics.mockResolvedValue({ data: [{ id: 5, title: 'Arrays' }] })
    markTopicComplete.mockResolvedValue({ data: { topicsCompleted: 1 } })
    renderSubject('student', 3)
    fireEvent.click(await screen.findByRole('button', { name: 'Mark Done' }))
    const completed = await screen.findByRole('button', { name: 'Completed' })
    expect(completed).toBeDisabled()
    fireEvent.click(completed)
    expect(markTopicComplete).toHaveBeenCalledTimes(1)
    expect(markTopicComplete).toHaveBeenCalledWith(5, { subjectId: 10, studentId: 3 })
  })
  it('allows admins to create topics but not to upload teacher-only materials', async () => {
    renderSubject('admin', 7)
    expect(await screen.findByRole('button', { name: 'Create topic' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Upload PDF' })).not.toBeInTheDocument()
  })
  it('lets an assigned teacher edit topic and save a private note with explicit association', async () => {
    getTopics.mockResolvedValue({ data: [{ id: 5, title: 'Arrays', description: 'Basics', orderIndex: 0 }] })
    api.put.mockResolvedValue({ data: { id: 5, title: 'Updated arrays', description: 'Basics', orderIndex: 0 } })
    api.post.mockResolvedValue({ data: { id: 7, title: 'Private note', fileName: 'Teacher note', textNote: true, topicId: 5 } })
    renderSubject('teacher', 2)
    fireEvent.click(await screen.findByRole('button', { name: 'Edit topic' }))
    fireEvent.change(screen.getByLabelText('Edit title'), { target: { value: 'Updated arrays' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save changes' }))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Updated arrays' })).toBeInTheDocument())
    expect(api.put).toHaveBeenCalledWith('/api/subjects/10/topics/5', { title: 'Updated arrays', description: 'Basics', orderIndex: 0 })
    fireEvent.change(screen.getByLabelText('Note title'), { target: { value: 'Private note' } })
    fireEvent.change(screen.getByLabelText('Note content'), { target: { value: 'Original notes about arrays' } })
    fireEvent.change(screen.getByLabelText('Note topic'), { target: { value: '5' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save private note' }))
    await waitFor(() => expect(screen.getByText('Private note')).toBeInTheDocument())
    expect(api.post).toHaveBeenCalledWith('/api/subjects/10/materials/notes', { title: 'Private note', content: 'Original notes about arrays', topicId: 5 })
    expect(generateNotes).not.toHaveBeenCalled()
  })
  it('previews private text and requires explicit deletion confirmation', async () => {
    getSubjectMaterials.mockResolvedValue({ data: [{ id: 7, title: 'Private PDF', fileName: 'notes.pdf' }] })
    getSubjectMaterialContent.mockResolvedValue({ data: 'Private extracted text' })
    api.delete.mockResolvedValue({})
    renderSubject('teacher', 2)
    fireEvent.click(await screen.findByRole('button', { name: 'View' }))
    expect(await screen.findByText('Private extracted text')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Delete material' }))
    expect(api.delete).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Confirm delete' }))
    await waitFor(() => expect(screen.queryByText('Private extracted text')).not.toBeInTheDocument())
    expect(api.delete).toHaveBeenCalledWith('/api/subjects/10/materials/7')
  })
  it('uses the saved education profile by default and sends only explicit level overrides', async () => {
    getTopics.mockResolvedValue({ data: [{ id: 5, title: 'Arrays' }] })
    generateNotes.mockResolvedValue({ data: { content: 'Arrays hold multiple elements.' } })
    renderSubject('student', 3)
    const button = await screen.findByRole('button', { name: 'AI Notes' })
    expect(screen.getByLabelText('Optional study level override')).toHaveValue('')
    fireEvent.click(button)
    await waitFor(() => expect(generateNotes).toHaveBeenCalledWith({ topicId: 5, topicName: 'Arrays', noteType: 'explanation' }))
    fireEvent.change(screen.getByLabelText('Optional study level override'), { target: { value: 'Grade 8 revision' } })
    fireEvent.click(screen.getByRole('button', { name: 'AI Notes' }))
    await waitFor(() => expect(generateNotes).toHaveBeenCalledWith({ topicId: 5, topicName: 'Arrays', gradeLevel: 'Grade 8 revision', noteType: 'explanation' }))
  })

})
