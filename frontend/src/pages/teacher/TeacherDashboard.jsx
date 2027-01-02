import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api, { getClasses, getExams, getSubjects } from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import {
  ArrowUpRight, BarChart3, BookOpen, Brain, ChevronRight,
  ClipboardList, Clock3, GraduationCap, HelpCircle, MessageSquare,
  PenSquare, Play, Users
} from 'lucide-react'

function greeting() {
  const hour = new Date().getHours()
  return hour < 12 ? 'morning' : hour < 17 ? 'afternoon' : 'evening'
}

function normalizeList(response) {
  const items = Array.isArray(response?.data) ? response.data : response?.data?.content
  if (!Array.isArray(items)) throw new Error('Invalid workspace response')
  const page = response.page || (Array.isArray(response.data) ? null : response.data)
  const partial = page?.last === false || Number(page?.totalPages || 0) > 1
  return { items, partial }
}

const INITIAL = { subjects: [], classes: [], exams: [], doubts: [] }

export default function TeacherDashboard() {
  const { user, userFullName } = useAuth()
  const [records, setRecords] = useState(INITIAL)
  const [failures, setFailures] = useState({})
  const [partialExams, setPartialExams] = useState(false)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    let active = true
    const resources = [
      ['subjects', getSubjects()],
      ['classes', getClasses()],
      // Bound dashboard data. If further pages exist, label the visible count
      // rather than falsely presenting the first page as a platform-wide total.
      ['exams', getExams({ page: 0, size: 100, sort: 'id,desc' })],
      ['doubts', api.get('/api/doubts')],
    ]
    Promise.allSettled(resources.map(([, request]) => request.then(normalizeList)))
      .then(results => {
        if (!active) return
        const data = { ...INITIAL }, errors = {}
        results.forEach((result, index) => {
          const key = resources[index][0]
          if (result.status === 'fulfilled') {
            data[key] = result.value.items
            if (key === 'exams') setPartialExams(result.value.partial)
          } else errors[key] = true
        })
        setRecords(data)
        setFailures(errors)
        setLoading(false)
      })
    return () => { active = false }
  }, [user?.id])

  // Server-side authorization remains required; scope client display defensively
  // so an unexpected unfiltered response never turns into another teacher's metrics.
  const sameId = (left, right) => left != null && right != null && String(left) === String(right)
  const subjects = records.subjects.filter(subject => sameId(subject.teacherId, user?.id))
  const subjectIds = new Set(subjects.map(subject => String(subject.id)))
  const classIds = new Set(subjects.filter(subject => subject.classId != null).map(subject => String(subject.classId)))
  const classes = records.classes.filter(group => classIds.has(String(group.id)))
  const exams = records.exams.filter(exam => sameId(exam.createdBy, user?.id))
  const doubts = records.doubts.filter(doubt => doubt.subjectId != null && subjectIds.has(String(doubt.subjectId)))
  const activeExams = exams.filter(exam => exam.status === 'active')
  const openDoubts = doubts.filter(doubt => doubt.status === 'open').length
  const first = (userFullName || 'Teacher').split(' ')[0]
  const recentExams = activeExams.slice(0, 3)
  const classesUnavailable = failures.subjects || failures.classes
  const doubtsUnavailable = failures.subjects || failures.doubts
  const stats = [
    { label: 'My subjects', value: subjects.length, note: 'Assigned teaching subjects', icon: BookOpen, tone: 'green', path: '/subjects', unavailable: failures.subjects },
    { label: 'My classes', value: classes.length, note: 'Classes linked to your subjects', icon: Users, tone: 'blue', path: '/classes', unavailable: classesUnavailable },
    { label: partialExams ? 'Active exams (listed)' : 'Active exams', value: activeExams.length, note: partialExams ? 'Only the loaded assessment page' : `${exams.length} owned assessments`, icon: ClipboardList, tone: 'purple', path: '/exams', unavailable: failures.exams },
    { label: 'Assigned open doubts', value: openDoubts, note: 'Awaiting teacher follow-up', icon: HelpCircle, tone: 'orange', path: '/doubts', unavailable: doubtsUnavailable },
  ]

  return <div className="teacher-workspace">
    <header className="teacher-workspace-header">
      <div>
        <div className="teacher-eyebrow"><GraduationCap size={14} /> Teaching workspace <span>/</span> Overview</div>
        <h1>Good {greeting()}, {first}.</h1>
        <p>Manage your courses, prepare assessments and support your assigned learners.</p>
      </div>
      <div className="teacher-header-actions">
        <Link to="/subjects" className="teacher-outline-btn"><BookOpen size={15} /> My subjects</Link>
        <Link to="/exams/create" className="teacher-primary-btn"><PenSquare size={15} /> Create exam</Link>
      </div>
    </header>

    {Object.keys(failures).length > 0 && <div className="studio-dashboard-alert" role="alert">Some teaching records are unavailable. Refresh to try again; the remaining records are still shown.</div>}
    <div className="teacher-kpi-grid">
      {stats.map(stat => {
        const Icon = stat.icon
        return <Link className="teacher-kpi" key={stat.path} to={stat.path}>
          <div className={`teacher-kpi-icon ${stat.tone}`}><Icon size={18} /></div>
          <span>{stat.label}</span>
          <strong>{loading || stat.unavailable ? '—' : stat.value}</strong>
          <small>{stat.unavailable ? 'Unavailable' : loading ? 'Loading…' : stat.note}</small>
        </Link>
      })}
    </div>

    <div className="teacher-grid teacher-grid-main">
      <section className="teacher-panel">
        <div className="teacher-panel-heading">
          <div><h2><BookOpen size={17} /> My subjects</h2><p>Open a subject to manage topics and learning material.</p></div>
          <Link to="/subjects" className="teacher-panel-link">View all <ChevronRight size={13} /></Link>
        </div>
        {loading ? <p role="status" className="teacher-empty">Loading assigned subjects…</p> : failures.subjects ? <p className="teacher-empty">Subject information is unavailable.</p> :
          <div className="teacher-subject-list">
            {subjects.slice(0, 4).map(subject => <Link className="teacher-subject-row" to={`/subjects/${subject.id}`} key={subject.id}>
              <span style={{ background: 'var(--primary)' }} /><div><strong>{subject.name}</strong><small>{subject.description || 'Learning resources and topics'}</small></div><ChevronRight size={14} />
            </Link>)}
            {!subjects.length && <div className="teacher-empty"><BookOpen size={24} /><span>No subjects assigned yet.</span></div>}
          </div>}
        <Link to="/classes" className="teacher-panel-link" style={{ marginTop: 14, display: 'inline-flex' }}><Users size={15} /> View assigned classes and rosters <ChevronRight size={13} /></Link>
      </section>
      <section className="teacher-panel">
        <div className="teacher-panel-heading">
          <div><h2><Play size={17} /> Active assessments</h2><p>Assessments you created with active status.</p></div>
          <Link to="/exams" className="teacher-icon-link" aria-label="View assessments"><ArrowUpRight size={16} /></Link>
        </div>
        {loading ? <p role="status" className="teacher-empty">Loading assessments…</p> : failures.exams ? <p className="teacher-empty">Assessment information is unavailable.</p> : recentExams.length === 0 ?
          <div className="teacher-empty"><Clock3 size={25} /><span>{partialExams ? 'No active exams in the loaded page.' : 'No active exams.'}</span><Link to="/exams/create">Create an exam</Link></div> :
          <div className="teacher-exam-list">
            {recentExams.map(exam => <div className="teacher-exam-row" key={exam.id}>
              <span className="teacher-exam-icon"><Play size={14} /></span><div><strong>{exam.title}</strong><small>{exam.durationMinutes} min · {exam.totalMarks} marks</small></div><span className="teacher-status">Active</span>
            </div>)}
          </div>}
        {partialExams && !loading && !failures.exams && <p className="teacher-empty">This summary covers the loaded assessment page only. <Link to="/exams">View all exams</Link></p>}
      </section>
    </div>

    <div className="teacher-grid teacher-grid-lower">
      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><MessageSquare size={17} /> Learner support</h2><p>Review questions and actual assessment results.</p></div></div>
        <div className="teacher-support-list">
          <div><span className="teacher-support-icon orange"><HelpCircle size={16} /></span><div><strong>{loading ? 'Loading doubts…' : doubtsUnavailable ? 'Doubt information unavailable' : `${openDoubts} assigned open doubts`}</strong><small>Academic questions in your subjects</small></div><Link to="/doubts">Review</Link></div>
          <div><span className="teacher-support-icon green"><BarChart3 size={16} /></span><div><strong>Student analytics</strong><small>Review recorded assessment results and progress</small></div><Link to="/analytics">Open</Link></div>
        </div>
      </section>
      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><PenSquare size={17} /> Prepare teaching material</h2><p>Draft, review and use study content in your courses.</p></div></div>
        <div className="teacher-support-list">
          <div><span className="teacher-support-icon green"><ClipboardList size={16} /></span><div><strong>Question bank</strong><small>Review and prepare practice questions</small></div><Link to="/question-bank">Open</Link></div>
          <div><span className="teacher-support-icon blue"><BookOpen size={16} /></span><div><strong>Study Library</strong><small>Browse curated academic chapters</small></div><Link to="/curriculum">Browse</Link></div>
          <div><span className="teacher-support-icon green"><Brain size={16} /></span><div><strong>AI Study Workspace</strong><small>Draft educational explanations and notes for review</small></div><Link to="/assistant">Open</Link></div>
        </div>
      </section>
    </div>
  </div>
}
