// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import api, { sendChat } from '../services/apiService'
import { MemoryRouter } from 'react-router-dom'
import AssistantPage from './AssistantPage'

vi.mock('../services/apiService', () => ({ default: { get: vi.fn(), post: vi.fn() }, sendChat: vi.fn() }))
vi.mock('../context/auth-context', () => ({ useAuth: () => ({ userRole: 'student' }) }))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn() } }))

describe('Assistant message rendering', () => {
  afterEach(cleanup)
  beforeEach(() => { api.get.mockReset(); api.post.mockReset(); api.get.mockResolvedValue({ data: { educationLevel: null, grade: null } }) })
  it('renders untrusted user and AI HTML as inert text while preserving bold syntax', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    const userMarkup = '<img src=x onerror="alert(1)">'
    const assistantMarkup = '<script>alert(2)</script>'
    sendChat.mockResolvedValueOnce({ data: { reply: `${assistantMarkup} **Safe bold**`, sourceMode: 'web' } })
    const { container } = render(<MemoryRouter><AssistantPage /></MemoryRouter>)
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: userMarkup } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    await waitFor(() => expect(screen.getByText('Safe bold')).toBeInTheDocument())
    expect(screen.getByText(userMarkup)).toBeInTheDocument()
    expect(screen.getByText(assistantMarkup, { exact: false })).toBeInTheDocument()
    expect(container.querySelector('.chat-window img, .chat-window script')).toBeNull()
    expect(screen.getByText('Safe bold').tagName).toBe('STRONG')
  })

  it('sends the selected curriculum identifier and displays genuine chapter sources', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    api.get.mockResolvedValueOnce({ data: { id: 'fraction-intro', grade: 4, title: 'Fractions', subject: 'Mathematics' } })
    sendChat.mockResolvedValueOnce({ data: { reply: 'A fraction represents part of a whole.', sourceMode: 'curriculum context + study AI', sources: [{ id: 'fraction-intro', grade: 4, subject: 'Mathematics', title: 'Fractions' }] } })
    render(<MemoryRouter initialEntries={['/assistant?curriculumId=fraction-intro']}><AssistantPage /></MemoryRouter>)
    expect(await screen.findByText('Fractions')).toBeInTheDocument()
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Explain fractions' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    await waitFor(() => expect(sendChat).toHaveBeenCalledWith(expect.objectContaining({ curriculumId: 'fraction-intro', grade: 4, message: 'Explain fractions' })))
    expect(await screen.findByRole('link', { name: 'Fractions' })).toHaveAttribute('href', '/curriculum/fraction-intro')
    expect(screen.getByText('Curriculum context + study AI')).toBeInTheDocument()
    expect(screen.queryByText('Saved study answer')).not.toBeInTheDocument()
  })

  it('shows the persisted education context without sending course profile fields to the AI endpoint', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    api.get.mockResolvedValueOnce({ data: { educationLevel: 'POSTGRADUATE', courseName: 'MCA', studyYear: 2 } })
    sendChat.mockResolvedValueOnce({ data: { reply: 'Study explanation.' } })
    render(<MemoryRouter><AssistantPage /></MemoryRouter>)
    expect(await screen.findByText('Postgraduate · MCA · Year 2')).toBeInTheDocument()
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Explain recursion' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    await waitFor(() => expect(sendChat).toHaveBeenCalledWith({ message: 'Explain recursion', history: [] }))
  })

  it('explains the study-only policy when the API rejects a request', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    sendChat.mockRejectedValueOnce({ response: { status: 400 } })
    render(<MemoryRouter><AssistantPage /></MemoryRouter>)
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Unrelated request' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    expect(await screen.findByText(/Please rephrase the request as a study question/i)).toBeInTheDocument()
  })
  it('only labels a response saved when the API confirms its cached source mode, retaining chapter citations', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    sendChat.mockResolvedValueOnce({ data: {
      reply: 'Recursion is a function calling itself with a base case.',
      sourceMode: 'cached study answer',
      sources: [{ id: 'recursion-intro', title: 'Recursion', grade: 12, subject: 'Computer Science' }],
    } })
    render(<MemoryRouter><AssistantPage /></MemoryRouter>)
    expect(screen.queryByText('Saved study answer')).not.toBeInTheDocument()
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Explain recursion' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    expect(await screen.findByText('Saved study answer')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Recursion' })).toHaveAttribute('href', '/curriculum/recursion-intro')
  })

  it('shows feedback only on cache-backed receipt and submits one bounded boolean vote', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    sendChat.mockResolvedValueOnce({ data: {
      reply: 'Fractions represent parts of a whole.',
      sourceMode: 'cached study answer',
      feedbackReceipt: 'signed-receipt-only',
    } })
    api.post.mockResolvedValueOnce({ data: { helpful: false } })
    render(<MemoryRouter><AssistantPage /></MemoryRouter>)
    expect(screen.queryByRole('button', { name: 'Helpful', exact: true })).not.toBeInTheDocument()
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Explain fractions' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Not helpful', exact: true }))
    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/api/ai/feedback', { receipt: 'signed-receipt-only', helpful: false }))
    expect(await screen.findByText(/Feedback saved/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Not helpful', exact: true })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Not helpful', exact: true })).toHaveAttribute('aria-pressed', 'true')
    fireEvent.click(screen.getByRole('button', { name: 'Helpful', exact: true }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })

  it('labels a held-answer fallback as curated material, not fresh AI or saved answer', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    sendChat.mockResolvedValueOnce({ data: {
      reply: 'Learner reports flagged a saved explanation as potentially unreliable. Here is matching curated study material instead.',
      sourceMode: 'curriculum excerpt',
    } })
    render(<MemoryRouter><AssistantPage /></MemoryRouter>)
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Explain fractions' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    expect(await screen.findByText('Curated study material')).toBeInTheDocument()
    expect(screen.queryByText('Saved study answer')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Helpful', exact: true })).not.toBeInTheDocument()
  })

})
