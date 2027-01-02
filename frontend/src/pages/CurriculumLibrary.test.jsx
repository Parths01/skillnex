// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, it, expect, vi } from 'vitest'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import CurriculumLibrary from './CurriculumLibrary'
import api from '../services/apiService'

vi.mock('../services/apiService', () => ({ default: { get: vi.fn(), post: vi.fn(), put: vi.fn() } }))
vi.mock('../context/auth-context', () => ({ useAuth: () => ({ userRole: 'student' }) }))

const chapter = {
  id: 'fractions-4',
  grade: 4,
  title: 'Fractions',
  subject: 'Mathematics',
  summary: 'Understand parts of a whole.',
  concepts: ['Equivalent fractions'],
}
function renderLibrary(path = '/curriculum') {
  return render(<MemoryRouter initialEntries={[path]}>
    <Routes><Route path="/curriculum" element={<CurriculumLibrary />} /><Route path="/curriculum/:chapterId" element={<CurriculumLibrary />} /></Routes>
  </MemoryRouter>)
}

describe('Unified study library', () => {
  beforeEach(() => vi.clearAllMocks())
  afterEach(cleanup)

  it('loads the catalog, applies grade and subject filters, searches, and opens the chapter details', async () => {
    api.get.mockImplementation(async (url) => {
      if (url === '/api/auth/me/education') return { data: { educationLevel: null, grade: null } }
      if (url === '/api/curriculum/filters') return { data: { grades: [4], subjects: ['Mathematics'] } }
      if (url === '/api/curriculum/fractions-4') return { data: { ...chapter, notes: 'Divide the whole into equal parts.', practice: ['What is one half of eight?'], keywords: ['fractions'] } }
      return { data: { content: [chapter], number: 0, size: 48, totalElements: 1, totalPages: 1 } }
    })
    renderLibrary()
    expect(await screen.findByRole('heading', { name: 'Fractions' }, { timeout: 5000 })).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Grade'), { target: { value: '4' } })
    await waitFor(() => expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { grade: 4, page: 0, size: 48 } }))
    fireEvent.change(screen.getByLabelText('Subject'), { target: { value: 'Mathematics' } })
    fireEvent.change(screen.getByLabelText('Search chapters or concepts'), { target: { value: 'fraction' } })
    fireEvent.click(screen.getByRole('button', { name: 'Search' }))
    await waitFor(() => expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { grade: 4, subject: 'Mathematics', q: 'fraction', page: 0, size: 48 } }))
    fireEvent.click(await screen.findByRole('link', { name: /fractions/i }))
    expect(await screen.findByText('Divide the whole into equal parts.')).toBeInTheDocument()
    expect(screen.getByText('Equivalent fractions')).toBeInTheDocument()
    expect(screen.getByText(/What is one half of eight/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Ask AI about this chapter/i })).toHaveAttribute('href', '/assistant?curriculumId=fractions-4')
  })

  it('defaults to the saved education grade while allowing other grades to be browsed', async () => {
    api.get.mockImplementation(async (url) => {
      if (url === '/api/auth/me/education') return { data: { educationLevel: 'SCHOOL', grade: 4 } }
      if (url === '/api/curriculum/filters') return { data: { subjects: ['Mathematics'] } }
      return { data: { content: [chapter], totalElements: 1, totalPages: 1 } }
    })
    renderLibrary()
    await waitFor(() => expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { grade: 4, page: 0, size: 48 } }))
    expect(screen.getByLabelText('Grade')).toHaveValue('4')
    fireEvent.change(screen.getByLabelText('Grade'), { target: { value: '7' } })
    await waitFor(() => expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { grade: 7, page: 0, size: 48 } }))
  })

  it('renders the intercepted paginated list for the saved Grade 10 profile and keeps total count across pages', async () => {
    api.get.mockImplementation(async (url, config) => {
      if (url === '/api/auth/me/education') return { data: { educationLevel: 'SCHOOL', grade: 10 } }
      if (url === '/api/curriculum/filters') return { data: { subjects: ['Mathematics', 'Science'] } }
      const page = config.params.page
      return {
        data: [{ id: page === 0 ? 'trigonometry-10' : 'biology-10', grade: 10, subject: page === 0 ? 'Mathematics' : 'Science', title: page === 0 ? 'Trigonometry' : 'Life Processes', concepts: ['Foundations'] }],
        page: { number: page, size: 48, totalElements: 57, totalPages: 2, first: page === 0, last: page === 1 },
      }
    })
    renderLibrary()
    expect(await screen.findByRole('heading', { name: 'Trigonometry' }, { timeout: 5000 })).toBeInTheDocument()
    expect(screen.getByLabelText('Grade')).toHaveValue('10')
    expect(screen.getByText('57 results')).toBeInTheDocument()
    expect(screen.getByText('Page 1 of 2')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled()
    fireEvent.click(screen.getByRole('button', { name: 'Next' }))
    expect(await screen.findByRole('heading', { name: 'Life Processes' }, { timeout: 5000 })).toBeInTheDocument()
    expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { grade: 10, page: 1, size: 48 } })
    expect(screen.getByText('57 results')).toBeInTheDocument()
    expect(screen.getByText('Page 2 of 2')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Next' })).toBeDisabled()
  })

  it('uses a postgraduate course profile, labels higher-ed chapters and lets the student override for school revision', async () => {
    const advanced = { id: 'pg-mca-dsa', grade: null, stage: 'POSTGRADUATE', courses: ['MCA'], subject: 'Computer Science', title: 'Algorithm analysis', summary: 'Compare time costs.' }
    api.get.mockImplementation(async (url) => {
      if (url === '/api/auth/me/education') return { data: { educationLevel: 'POSTGRADUATE', courseName: 'MCA', grade: null } }
      if (url === '/api/curriculum/progress') return { data: [] }
      if (url === '/api/curriculum/recommendations') return { data: { recommendations: [] } }
      if (url === '/api/curriculum/filters') return { data: { subjects: ['Computer Science'] } }
      if (url === '/api/curriculum/pg-mca-dsa') return { data: { ...advanced, notes: 'Compare upper bounds.', practice: ['Explain logarithmic time.'], practiceAnswers: ['The cost grows with the logarithm of input size.'] } }
      return { data: { content: [advanced], totalElements: 1, totalPages: 1 } }
    })
    renderLibrary()
    expect(await screen.findByRole('heading', { name: 'Algorithm analysis' })).toBeInTheDocument()
    expect(screen.getByLabelText('Grade')).toHaveValue('POSTGRADUATE')
    expect(screen.getByLabelText('Course')).toHaveValue('MCA')
    expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { stage: 'POSTGRADUATE', course: 'MCA', page: 0, size: 48 } })
    fireEvent.change(screen.getByLabelText('Grade'), { target: { value: '9' } })
    await waitFor(() => expect(api.get).toHaveBeenCalledWith('/api/curriculum', { params: { grade: 9, page: 0, size: 48 } }))
    expect(screen.queryByText('Grade null')).not.toBeInTheDocument()
    fireEvent.click(await screen.findByRole('link', { name: /Algorithm analysis/i }))
    expect(await screen.findByText('Compare upper bounds.')).toBeInTheDocument()
    expect(screen.getByText('The cost grows with the logarithm of input size.')).toBeInTheDocument()
  })

  it('records chapter completion independently and submits confirmed self-assessment', async () => {
    const record = { chapterId: chapter.id, completed: false, attempts: 0, correctAnswers: 0, totalQuestions: 0, assessmentMode: 'self_assessed' }
    api.get.mockImplementation(async url => {
      if (url === '/api/curriculum/progress') return { data: [record] }
      return { data: { ...chapter, notes: 'Divide evenly.', practice: ['What is one half of eight?', 'What is one quarter of eight?'] } }
    })
    api.put.mockResolvedValue({ data: { ...record, completed: true } })
    api.post.mockResolvedValue({ data: { ...record, completed: true, attempts: 1, correctAnswers: 1, totalQuestions: 2 } })
    renderLibrary('/curriculum/fractions-4')
    fireEvent.click(await screen.findByRole('button', { name: 'Mark complete' }))
    expect(await screen.findByRole('button', { name: 'Reopen chapter' })).toBeInTheDocument()
    expect(api.put).toHaveBeenCalledWith('/api/curriculum/progress/fractions-4', { completed: true })
    expect(api.post).not.toHaveBeenCalled()
    const first = screen.getByRole('group', { name: /What is one half/ })
    const second = screen.getByRole('group', { name: /What is one quarter/ })
    const submit = screen.getByRole('button', { name: 'Save self-assessment' })
    expect(submit).toBeDisabled()
    fireEvent.click(within(first).getByLabelText('Correct after review'))
    fireEvent.click(within(second).getByLabelText('Needs review'))
    expect(submit).toBeDisabled()
    fireEvent.click(screen.getByLabelText('I have attempted and reviewed these questions myself.'))
    expect(submit).toBeEnabled()
    fireEvent.click(submit)
    expect(await screen.findByText('1 of 2 questions self-rated correct across all attempts')).toBeInTheDocument()
    expect(api.post).toHaveBeenCalledWith('/api/curriculum/progress/fractions-4/practice', { correctAnswers: 1, totalQuestions: 2 })
    expect(submit).toBeDisabled()
  })
  it('renders only server-backed recommendation reasons and scores', async () => {
    api.get.mockImplementation(async url => {
      if (url === '/api/auth/me/education') return { data: { educationLevel: 'SCHOOL', grade: 4 } }
      if (url === '/api/curriculum/progress') return { data: [] }
      if (url === '/api/curriculum/recommendations') return { data: { message: 'Review based on your practice.', recommendations: [{ chapterId: 'weak-4', grade: 4, subject: 'Mathematics', title: 'Division', kind: 'WEAK', reason: 'Your self-assessment indicates more review may help.', scorePercent: 25, attemptCount: 2 }] } }
      if (url === '/api/curriculum/filters') return { data: { subjects: ['Mathematics'] } }
      return { data: { content: [], totalElements: 0, totalPages: 0 } }
    })
    renderLibrary()
    expect(await screen.findByText('Your self-assessment indicates more review may help.')).toBeInTheDocument()
    expect(screen.getByText('25% self-rated correct · 2 attempts')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Division/ })).toHaveAttribute('href', '/curriculum/weak-4')
  })

  it('shows a recoverable error rather than invented study content', async () => {
    api.get.mockRejectedValue(new Error('Unavailable'))
    renderLibrary()
    expect(await screen.findByRole('heading', { name: 'Study library is temporarily unavailable' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Fractions' })).not.toBeInTheDocument()
  })
})
