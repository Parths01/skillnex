// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, fireEvent, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { MemoryRouter } from 'react-router-dom'
import api from '../../services/apiService'
import AIUsage from './AIUsage'
import AuditLogs from './AuditLogs'
import PlatformDashboard from './PlatformDashboard'
import SystemMonitor from './SystemMonitor'
vi.mock('../../services/apiService', () => ({ default: { get: vi.fn() } }))
vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ userFullName: 'Admin Example' }) }))
const health = { database: true, databaseMs: 3, aiConfigured: false, model: 'gemini-example', checkedAt: '2027-01-01T00:00:00Z' }
const telemetry = { counts: {users: 9, activeUsers: 7, student: 6, teacher: 2, admin: 1, subjects: 4, exams: 5, activeExams: 2, classes: 2, enrolledLearners: 4, enrollments: 5}, trend: [{day: '2027-01-01', events: 4, ai: 2}], aiRequests: 2, aiSuccessfulResponses: 1, aiErrorResponses: 1, aiBreakdown: {'AI notes': 2}, averageAiMs: 117, recentEvents: [{id: 1, category: 'AI notes', role: 'student', method: 'POST', status: 200, durationMs: 117, timestamp: '2027-01-01T00:00:00Z'}], health }
describe('admin telemetry', () => {
  beforeEach(() => { api.get.mockReset(); api.get.mockImplementation(url => Promise.resolve({ data: url.endsWith('/health') ? health : telemetry })) })
  afterEach(cleanup)
  it('shows measured AI latency without inventing provider health', async () => {
    render(<AIUsage/>)
    expect(await screen.findByText('117 ms')).toBeInTheDocument()
    expect(screen.getByText('Not configured')).toBeInTheDocument()
    expect(screen.getByText('Provider availability not tested')).toBeInTheDocument()
    expect(within(screen.getByText('HTTP error responses').closest('.ai-kpi-card')).getByText('1')).toBeInTheDocument()
    expect(screen.queryByText('99.5%')).not.toBeInTheDocument()
  })
  it('filters recorded events by request category or role', async () => {
    render(<AuditLogs/>)
    expect(await screen.findByText('POST · HTTP 200 · 117 ms')).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Search activity'), {target: {value: 'absent'}})
    expect(screen.getByText('No matching events')).toBeInTheDocument()
  })
  it('shows actual account totals', async () => {
    render(<MemoryRouter><PlatformDashboard/></MemoryRouter>)
    expect(await screen.findByText('Active accounts: 7')).toBeInTheDocument()
    expect(screen.getByText('9')).toBeInTheDocument()
    expect(screen.getByText('Active enrolled learners: 4')).toBeInTheDocument()
  })
  it('checks only admin health and does not infer API provider availability', async () => {
    render(<SystemMonitor/>)
    expect(await within(screen.getByText('Database', {exact:true}).closest('.monitor-service-row')).findByText('3 ms')).toBeInTheDocument()
    expect(screen.getByText('Not configured')).toBeInTheDocument()
    expect(api.get).toHaveBeenCalledWith('/api/admin/health')
  })
  it('shows explicit unavailable states rather than a fabricated success', async () => {
    api.get.mockRejectedValue(Error('offline'))
    render(<AIUsage/>)
    expect(await screen.findByRole('alert')).toHaveTextContent('unavailable')
  })
})
