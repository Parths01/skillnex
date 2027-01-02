// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, it, expect, vi } from 'vitest'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import CurriculumLibrary from './CurriculumLibrary'
import api from '../services/apiService'

vi.mock('../services/apiService', () => ({ default: { get: vi.fn() } }))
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

  it('shows a recoverable error rather than invented study content', async () => {
    api.get.mockRejectedValue(new Error('Unavailable'))
    renderLibrary()
    expect(await screen.findByRole('heading', { name: 'Study library is temporarily unavailable' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Fractions' })).not.toBeInTheDocument()
  })
})
