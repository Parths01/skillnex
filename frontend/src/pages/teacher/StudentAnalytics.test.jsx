// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { render,screen,cleanup } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach,afterEach,describe,it,expect,vi } from 'vitest'
import api from '../../services/apiService'
import StudentAnalytics from './StudentAnalytics'
vi.mock('../../context/auth-context',()=>({useAuth:()=>({user:{id:8}})}))
vi.mock('../../services/apiService',()=>({default:{get:vi.fn()}}))
const empty={summary:{submissions:0,scoredSubmissions:0,averageScorePercent:null,passRatePercent:null,studentsReached:0,assignedStudents:0,assignedSubjects:0,examCount:0,activeExams:0,subjectsCovered:0,attempts:2,inProgress:1,terminated:1,expired:0},subjects:[],recentResults:[],monitoringEvents:[]}
describe('teacher analytics',()=>{
 beforeEach(()=>{api.get.mockReset()});afterEach(cleanup)
 it('distinguishes no marks from zero percent and uses server-scoped data',async()=>{
  api.get.mockResolvedValue({data:empty});render(<MemoryRouter><StudentAnalytics/></MemoryRouter>)
  expect(await screen.findByText('Scored completed attempts only')).toBeInTheDocument();expect(screen.getAllByText('—')).toHaveLength(2)
  expect(screen.queryByText('0.0%')).not.toBeInTheDocument();expect(screen.getByText('No closed attempts recorded yet.')).toBeInTheDocument();expect(api.get).toHaveBeenCalledWith('/api/teacher/analytics')
 })
 it('shows explicit error rather than fabricated metrics',async()=>{
  api.get.mockRejectedValueOnce(new Error('offline'));render(<MemoryRouter><StudentAnalytics/></MemoryRouter>)
  expect(await screen.findByRole('alert')).toHaveTextContent('could not be loaded');expect(screen.queryByText('Average score')).not.toBeInTheDocument()
 })
})
