// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { createElement } from 'react'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { MemoryRouter } from 'react-router-dom'
import TeacherMaterials from '../../pages/teacher/TeacherMaterials'
import StudentMaterials from '../../pages/student-self/StudentMaterials'
import api from '../../services/apiService'

vi.mock('../../services/apiService', () => ({ default: { get: vi.fn(), put: vi.fn(), delete: vi.fn() } }))
vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 7 } }) }))

const draft = { materialId: 20, subjectId: 7, className: 'Synthetic class', subjectName: 'Algebra',
  title: 'Study note', format: 'NOTE', publishedAt: null }
const review = { ...draft, content: 'Original teacher-authored note.', reviewDigest: 'a'.repeat(64), publishedMatchesDraft: false }
const published = { ...review, publishedAt: '2027-01-02T08:00:00Z', publishedTitle: review.title, publishedMatchesDraft: true }
function renderPage(Page) { render(<MemoryRouter>{createElement(Page)}</MemoryRouter>) }

describe('Material publication pages', () => {
  beforeEach(() => vi.resetAllMocks())
  afterEach(cleanup)
  it('requires review and explicit confirmation, publishes only the server digest, then confirms withdrawal', async () => {
    let current = draft
    api.get.mockImplementation(async url => url.endsWith('/20') ? { data: review } : { data: [current], page: { totalPages: 1 } })
    api.put.mockImplementation(async () => { current = published; return { data: published } })
    api.delete.mockImplementation(async () => { current = draft; return {} })
    renderPage(TeacherMaterials)
    fireEvent.click(await screen.findByRole('button', { name: 'Review material' }))
    expect(await screen.findByText('Original teacher-authored note.')).toBeInTheDocument()
    const button = screen.getByRole('button', { name: 'Publish reviewed material' })
    expect(button).toBeDisabled()
    fireEvent.click(screen.getByRole('checkbox'))
    fireEvent.click(button)
    expect(await screen.findByText('Published to enrolled students.')).toBeInTheDocument()
    expect(api.put).toHaveBeenCalledWith('/api/material-publications/teacher/20', { reviewDigest: review.reviewDigest, confirmed: true })
    fireEvent.click(screen.getByRole('button', { name: 'Unpublish' }))
    expect(api.delete).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Confirm withdrawal' }))
    expect(await screen.findByText('Publication withdrawn. Students cannot open it again.')).toBeInTheDocument()
    expect(api.delete).toHaveBeenCalledWith('/api/material-publications/teacher/20')
  })

  it('requires a new review after a stale digest instead of pretending to publish', async () => {
    api.get.mockImplementation(async url => url.endsWith('/20') ? { data: review } : { data: [draft], page: { totalPages: 1 } })
    api.put.mockRejectedValue({ response: { status: 409 } })
    renderPage(TeacherMaterials)
    fireEvent.click(await screen.findByRole('button', { name: 'Review material' }))
    await screen.findByText('Original teacher-authored note.')
    fireEvent.click(screen.getByRole('checkbox'))
    fireEvent.click(screen.getByRole('button', { name: 'Publish reviewed material' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('The private draft changed.')
    expect(screen.getByRole('button', { name: 'Publish reviewed material' })).toBeDisabled()
    fireEvent.click(screen.getByRole('button', { name: 'Reload material' }))
    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument())
    expect(screen.getByRole('checkbox')).not.toBeChecked()
  })

  it('shows student read-only material and clears content if publication or enrollment is withdrawn', async () => {
    let access = true
    api.get.mockImplementation(async url => {
      if (url.endsWith('/20')) {
        if (!access) throw { response: { status: 404 } }
        return { data: { ...draft, content: review.content, publishedAt: published.publishedAt } }
      }
      return { data: access ? [{ ...draft, publishedAt: published.publishedAt }] : [], page: { totalPages: 1 } }
    })
    renderPage(StudentMaterials)
    fireEvent.click(await screen.findByRole('button', { name: 'Read material' }))
    expect(await screen.findByText(review.content)).toBeInTheDocument()
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
    expect(api.put).not.toHaveBeenCalled()
    access = false
    fireEvent(window, new Event('focus'))
    expect(await screen.findByRole('alert')).toHaveTextContent('no longer available')
    expect(screen.queryByText(review.content)).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Read material' })).not.toBeInTheDocument()
  })

  it('keeps pages and errors honest when the list fails', async () => {
    api.get.mockRejectedValue(new Error('unavailable'))
    renderPage(StudentMaterials)
    expect(await screen.findByRole('alert')).toHaveTextContent('Materials could not be loaded')
    expect(screen.queryByRole('button', { name: 'Read material' })).not.toBeInTheDocument()
  })
})
