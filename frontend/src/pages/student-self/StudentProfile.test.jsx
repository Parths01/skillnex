// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { MemoryRouter } from 'react-router-dom'
import StudentProfile from './StudentProfile'
import api from '../../services/apiService'

vi.mock('../../services/apiService', () => ({ default: { get: vi.fn(), put: vi.fn() } }))
const empty = { educationLevel: null, grade: null, courseName: null, studyYear: null }

describe('Student education profile', () => {
  beforeEach(() => { vi.clearAllMocks(); api.get.mockResolvedValue({ data: empty }) })
  afterEach(cleanup)
  function display() { return render(<MemoryRouter><StudentProfile /></MemoryRouter>) }

  it('shows appropriate school/junior-college grades and saves a grade only', async () => {
    display()
    const level = await screen.findByLabelText('Education level *')
    fireEvent.change(level, { target: { value: 'SCHOOL' } })
    const schoolGrade = screen.getByLabelText('Grade *')
    expect(within(schoolGrade).getByRole('option', { name: 'Grade 10' })).toBeInTheDocument()
    expect(within(schoolGrade).queryByRole('option', { name: 'Grade 11' })).not.toBeInTheDocument()
    fireEvent.change(level, { target: { value: 'JUNIOR_COLLEGE' } })
    const juniorGrade = screen.getByLabelText('Grade *')
    expect(within(juniorGrade).queryByRole('option', { name: 'Grade 10' })).not.toBeInTheDocument()
    fireEvent.change(juniorGrade, { target: { value: '12' } })
    const payload = { educationLevel: 'JUNIOR_COLLEGE', grade: 12, courseName: null, studyYear: null }
    api.put.mockResolvedValueOnce({ data: payload })
    fireEvent.click(screen.getByRole('button', { name: /Save education profile/i }))
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/auth/me/education', payload))
    expect(await screen.findByText(/Education profile saved/)).toBeInTheDocument()
  })

  it('loads a saved profile and clears the grade when changing to an advanced course', async () => {
    api.get.mockResolvedValueOnce({ data: { educationLevel: 'SCHOOL', grade: 8, courseName: null, studyYear: null } })
    display()
    const level = await screen.findByLabelText('Education level *')
    expect(screen.getByLabelText('Grade *')).toHaveValue('8')
    fireEvent.change(level, { target: { value: 'POSTGRADUATE' } })
    expect(screen.queryByLabelText('Grade *')).not.toBeInTheDocument()
    fireEvent.change(screen.getByLabelText(/Course name/), { target: { value: 'MCA' } })
    fireEvent.change(screen.getByLabelText(/Study year/), { target: { value: '2' } })
    const payload = { educationLevel: 'POSTGRADUATE', grade: null, courseName: 'MCA', studyYear: 2 }
    api.put.mockResolvedValueOnce({ data: payload })
    fireEvent.click(screen.getByRole('button', { name: /Save education profile/i }))
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/api/auth/me/education', payload))
    expect(await screen.findByText('Postgraduate · MCA · Year 2')).toBeInTheDocument()
  })
})
