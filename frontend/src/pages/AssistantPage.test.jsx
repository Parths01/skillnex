// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { sendChat } from '../services/apiService'
import AssistantPage from './AssistantPage'

vi.mock('../services/apiService', () => ({ sendChat: vi.fn() }))
vi.mock('../context/auth-context', () => ({ useAuth: () => ({ userRole: 'student' }) }))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn() } }))

describe('Assistant message rendering', () => {
  afterEach(cleanup)
  it('renders untrusted user and AI HTML as inert text while preserving bold syntax', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    const userMarkup = '<img src=x onerror="alert(1)">'
    const assistantMarkup = '<script>alert(2)</script>'
    sendChat.mockResolvedValueOnce({ data: { reply: `${assistantMarkup} **Safe bold**`, sourceMode: 'web' } })
    const { container } = render(<AssistantPage />)
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: userMarkup } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    await waitFor(() => expect(screen.getByText('Safe bold')).toBeInTheDocument())
    expect(screen.getByText(userMarkup)).toBeInTheDocument()
    expect(screen.getByText(assistantMarkup, { exact: false })).toBeInTheDocument()
    expect(container.querySelector('.chat-window img, .chat-window script')).toBeNull()
    expect(screen.getByText('Safe bold').tagName).toBe('STRONG')
  })

  it('explains the study-only policy when the API rejects a request', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    sendChat.mockRejectedValueOnce({ response: { status: 400 } })
    render(<AssistantPage />)
    fireEvent.change(screen.getByPlaceholderText('Ask an academic study question…'), { target: { value: 'Unrelated request' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send message' }))
    expect(await screen.findByText(/Please rephrase the request as a study question/i)).toBeInTheDocument()
  })
})
