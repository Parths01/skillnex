// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import api from '../../services/apiService'
import toast from 'react-hot-toast'
import AllUsers from './AllUsers'

vi.mock('../../context/auth-context', () => ({ useAuth: () => ({ user: { id: 1, role: 'admin' } }) }))
vi.mock('../../services/apiService', () => ({ default: { get: vi.fn(), post: vi.fn(), put: vi.fn() } }))
vi.mock('react-hot-toast', () => ({ default: { error: vi.fn(), success: vi.fn() } }))

let accounts
function connectDirectoryMock() {
  api.get.mockImplementation(async (url, options) => {
    if (url.endsWith('/summary')) {
      const active = accounts.filter(user => user.isActive).length
      return { data: {total: accounts.length, active, inactive: accounts.length-active, students: accounts.filter(u=>u.role==='student').length, teachers: accounts.filter(u=>u.role==='teacher').length, admins: accounts.filter(u=>u.role==='admin').length} }
    }
    const { page, size, query, status, role } = options.params
    const filtered = accounts.filter(user => (role === 'all' || user.role === role) &&
      (status === 'all' || (status === 'active') === user.isActive) &&
      [user.fullName, user.email].some(text=>text.toLowerCase().includes(query.toLowerCase())))
    return { data: filtered.slice(page*size,(page+1)*size), page: { number: page, totalElements: filtered.length, totalPages: Math.ceil(filtered.length/size) } }
  })
}
describe('Admin account directory', () => {
  afterEach(() => { cleanup(); vi.restoreAllMocks() })
  beforeEach(() => {
    vi.resetAllMocks()
    accounts = []
    connectDirectoryMock()
  })

  it('requires adulthood confirmation and sends it with the account request', async () => {
    render(<AllUsers />)
    fireEvent.click(await screen.findByRole('button', { name: 'Add user' }))
    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Adult Teacher' } })
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'teacher@example.test' } })
    const password = `fixture-${crypto.randomUUID()}`
    fireEvent.change(screen.getByLabelText('Initial password'), { target: { value: password } })
    const checkbox = screen.getByRole('checkbox', { name: /person is 18 years of age or older/i })
    expect(checkbox).not.toBeChecked()
    expect(checkbox).toBeRequired()
    const form = screen.getByRole('button', { name: 'Create account' }).closest('form')
    fireEvent.submit(form)
    expect(api.post).not.toHaveBeenCalled()
    expect(toast.error).toHaveBeenCalledWith('Confirm that this person is at least 18 years old.')
    api.post.mockImplementationOnce(async () => {
      accounts.push({ id: 42, fullName: 'Adult Teacher', email: 'teacher@example.test', role: 'teacher', isActive:true })
      return { data: accounts[0] }
    })
    fireEvent.click(checkbox)
    fireEvent.submit(form)
    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/api/users', {
      fullName: 'Adult Teacher', email: 'teacher@example.test', password, role: 'teacher', ageConfirmed: true,
    }))
    expect(await screen.findByText('Adult Teacher')).toBeInTheDocument()
  })

  it('protects admin and self rows and confirms learner/staff status updates', async () => {
    accounts = [
      { id: 1, fullName: 'Current Admin', role: 'admin', email: 'admin@example.test', isActive: true },
      { id: 2, fullName: 'Other Admin', role: 'admin', email: 'other@example.test', isActive: true },
      { id: 3, fullName: 'Adult Learner', role: 'student', email: 'learner@example.test', isActive: true },
      { id: 4, fullName: 'Adult Teacher', role: 'teacher', email: 'teacher@example.test', isActive: false },
    ]
    api.put.mockImplementation(async (url, {isActive}) => {
      const id = Number(url.split('/').at(-1))
      accounts = accounts.map(u => u.id === id ? {...u,isActive} : u)
      return { data: accounts.find(u=>u.id===id) }
    })
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    render(<AllUsers />)
    const deactivate = await screen.findByRole('button', { name: 'Deactivate Adult Learner' })
    expect(screen.queryByRole('button', { name: 'Deactivate Current Admin' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Deactivate Other Admin' })).not.toBeInTheDocument()
    fireEvent.click(deactivate)
    expect(api.put).not.toHaveBeenCalled()
    confirm.mockReturnValue(true)
    fireEvent.click(deactivate)
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/users/3', { isActive: false }))
    expect(await screen.findByRole('button', { name: 'Re-enable Adult Learner' })).toBeInTheDocument()
    const learnerRow = screen.getByText('Adult Learner').closest('tr')
    expect(within(learnerRow).getByText('Suspended')).toBeInTheDocument()
    expect(within(screen.getByText('Active users').closest('.users-summary-card')).getByText('2')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Re-enable Adult Teacher' }))
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/users/4', { isActive: true }))
    expect(await screen.findByRole('button', { name: 'Deactivate Adult Teacher' })).toBeInTheDocument()
    expect(within(screen.getByText('Active users').closest('.users-summary-card')).getByText('3')).toBeInTheDocument()
  })

  it('uses true global totals and server search/pagination rather than filtering page one', async () => {
    accounts = Array.from({length: 31}, (_, index) => ({
      id: index + 2, fullName: `Learner ${index+1}`, email: `learner${index+1}@example.test`, role: 'student', isActive: index % 2 === 0,
    }))
    render(<AllUsers/>)
    expect(await screen.findByText('Showing 1–25 of 31 matching accounts')).toBeInTheDocument()
    expect(within(screen.getByText('Total users').closest('.users-summary-card')).getByText('31')).toBeInTheDocument()
    expect(screen.queryByText('Learner 31')).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button',{name:'Next'}))
    expect(await screen.findByText('Learner 31')).toBeInTheDocument()
    fireEvent.change(screen.getByRole('textbox',{name:'Search user directory'}), {target:{value:'learner31@'}})
    fireEvent.click(screen.getByRole('button',{name:'Search'}))
    expect(await screen.findByText('Showing 1–1 of 1 matching accounts')).toBeInTheDocument()
    expect(screen.getByText('Learner 31')).toBeInTheDocument()
    expect(within(screen.getByText('Total users').closest('.users-summary-card')).getByText('31')).toBeInTheDocument()
    expect(api.get).toHaveBeenCalledWith('/api/users',{params:expect.objectContaining({query:'learner31@',page:0,size:25})})
  })

  it('does not show zero accounts when loading fails and allows retry', async () => {
    api.get.mockRejectedValue(Error('offline'))
    render(<AllUsers/>)
    expect(await screen.findByText('Account totals are unavailable. Refresh to retry.')).toBeInTheDocument()
    expect(await screen.findByText('Could not load the user directory. No results are being displayed.')).toBeInTheDocument()
    expect(screen.queryByText('Total users')).not.toBeInTheDocument()
    connectDirectoryMock()
    fireEvent.click(screen.getByRole('button',{name:'Retry directory'}))
    expect(await screen.findByText('0 matching accounts')).toBeInTheDocument()
    expect(screen.getByText('Total users')).toBeInTheDocument()
  })
})
