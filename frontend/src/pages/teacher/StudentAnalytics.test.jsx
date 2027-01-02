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
 it('renders class-only scored evidence, coverage gap, and scheduled completion with no unsupported weakness claim',async()=>{
  const insights={scoredClassSubmissions:2,scoreDistribution:[{label:'Below 40%',count:1},{label:'80–100%',count:1}],topicCoverageGaps:[{topicId:7,topicTitle:'Fractions',subjectName:'Math',className:'Class A',recordedCompletions:1,enrolledLearners:2,coveragePercent:50}],learnerFollowUps:[{studentName:'Needs Review',subjectName:'Math',className:'Class A',scoredAttempts:2,belowThresholdCount:1,latestScorePercent:0}],scheduledExamCoverage:[{examId:9,examTitle:'Scheduled Exam',subjectName:'Math',className:'Class A',scheduledAt:'2027-01-01T10:00:00',status:'active',enrolledLearners:2,learnersWithAttempt:1,learnersWithCompletion:1}],elapsedInProgressDeadlines:1}
  api.get.mockResolvedValue({data:{...empty,insights}});render(<MemoryRouter><StudentAnalytics/></MemoryRouter>)
  expect(await screen.findByText('Class performance insights')).toBeInTheDocument();expect(screen.getByText('2 scored class submissions')).toBeInTheDocument();expect(screen.getByText('Needs Review')).toBeInTheDocument();expect(screen.getByText('Fractions')).toBeInTheDocument();expect(screen.getByText('Scheduled Exam · active')).toBeInTheDocument();expect(screen.getByText(/not a weak topic/)).toBeInTheDocument();expect(screen.getByText(/not a submission due date/)).toBeInTheDocument()
 })

})
