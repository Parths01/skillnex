// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { MemoryRouter } from 'react-router-dom'
import api from '../../services/apiService'
import AdminClasses from './AdminClasses'
vi.mock('../../services/apiService', () => ({ default: { get: vi.fn() } }))
const response = rows => Promise.resolve({ data:rows, page: { totalElements:rows.length, totalPages:rows.length ? 1 : 0 } })
describe('Admin class directory', () => {
  beforeEach(() => {
    api.get.mockReset()
    api.get.mockImplementation(url => {
      if (url.endsWith('/roster')) return response([{id:15,fullName:'Enrolled learner',isActive:false}])
      if (url.endsWith('/subjects')) return response([{id:7,name:'Discrete math',teacherId:12,teacherName:'Assigned teacher',teacherActive:true},{id:8,name:'Writing',teacherId:null}])
      return response([{id:3,name:'Adult class A',gradeLevel:'MCA',academicYear:'2026',enrolledStudents:1,subjects:2,activeTeachers:1}])
    })
  })
  afterEach(cleanup)
  it('shows actual class details with scoped roster and teacher names', async () => {
    render(<MemoryRouter><AdminClasses/></MemoryRouter>)
    fireEvent.click(await screen.findByRole('button',{name:'View roster for Adult class A'}))
    expect(await screen.findByText('Enrolled learner')).toBeInTheDocument()
    expect(screen.getByText('Suspended')).toBeInTheDocument()
    expect(await screen.findByText('Assigned teacher')).toBeInTheDocument()
    expect(screen.getByText('Unassigned')).toBeInTheDocument()
    expect(screen.getByRole('link',{name:'Discrete math'})).toHaveAttribute('href','/subjects/7')
    expect(api.get).toHaveBeenCalledWith('/api/admin/classes/3/roster',{params:{page:0,size:25}})
    expect(screen.queryByText(/@example/)).not.toBeInTheDocument()
  })
  it('distinguishes failed class loading from empty data', async () => {
    api.get.mockRejectedValue(Error('offline'))
    render(<MemoryRouter><AdminClasses/></MemoryRouter>)
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load classes')
    expect(screen.queryByText('No matching classes. Create a class from the academic setup page.')).not.toBeInTheDocument()
  })
})
