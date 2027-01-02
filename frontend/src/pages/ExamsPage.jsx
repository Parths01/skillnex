import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/auth-context'
import TeacherAssessments from './teacher/TeacherAssessments'
import {
  getExams, getMyExamAttempts, getTeacherExamResults, getSubjects
} from '../services/apiService'
import {
  ClipboardList, Clock, Award, Play, ChevronRight,
  Shield, CheckCircle2, Lock, Download, BarChart3, Wand2
} from 'lucide-react'
import toast from 'react-hot-toast'
import { exportCsv } from '../utils/exportCsv'

const examScheduleDate = value => new Date(/Z$|[+-]\d\d:\d\d$/.test(value) ? value : `${value}Z`)

const statusBadge = {
  completed: { bg: 'var(--success-bg)', text: 'var(--success-text)', icon: CheckCircle2, label: 'Completed' },
  in_progress: { bg: 'var(--warning-bg)', text: 'var(--warning-text)', icon: Clock, label: 'In Progress' },
  active: { bg: 'var(--primary-subtle)', text: 'var(--primary)', icon: Play, label: 'Available' },
  upcoming: { bg: 'var(--bg-section)', text: 'var(--text-muted)', icon: Lock, label: 'Upcoming' },
}

export default function ExamsPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [exams, setExams] = useState([])
  const [attempts, setAttempts] = useState({})
  const [teacherResults, setTeacherResults] = useState([])
  const [teacherSubjects, setTeacherSubjects] = useState([])
  const [selectedSubjectId, setSelectedSubjectId] = useState('all')
  const [loading, setLoading] = useState(true)
  const isTeacher = user?.role === 'teacher'

  useEffect(() => {
    const request = isTeacher
      ? Promise.all([getTeacherExamResults(user.id), getSubjects()])
      : Promise.all([getExams(), user?.id ? getMyExamAttempts(user.id) : Promise.resolve({ data: [] })])
    request
      .then(([firstRes, secondRes]) => {
        if (isTeacher) {
          setTeacherResults(firstRes.data || [])
          setTeacherSubjects((secondRes.data || []).filter(subject => subject.teacherId === user.id))
          return
        }
        const examsRes = firstRes
        const attemptsRes = secondRes
        setExams(examsRes.data || [])
        const map = {}
        ;(attemptsRes.data || []).forEach(a => {
          if (!map[a.examId] || a.id > map[a.examId].id) {
            map[a.examId] = a
          }
        })
        setAttempts(map)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user, isTeacher])

  const visibleTeacherResults = teacherResults.filter(result =>
    selectedSubjectId === 'all' || String(result.subjectId) === selectedSubjectId
  )

  const downloadTeacherResults = () => {
    const rows = visibleTeacherResults.map(result => ({
      Student: result.studentName,
      Subject: result.subjectName,
      Exam: result.examTitle,
      Score: result.score,
      'Total Marks': result.totalMarks,
      'Percentage (%)': result.percentage,
      Status: result.status,
      'Completed At': result.completedAt ? new Date(result.completedAt).toLocaleString() : '',
    }))
    try {
      exportCsv(rows, `skillnex-exam-results-${new Date().toISOString().slice(0, 10)}.csv`, 'No results for the selected subject')
    } catch {
      toast.error('Could not export exam results')
    }
  }

  const getExamStatus = (exam) => {
    const attempt = attempts[exam.id]
    if (['completed', 'terminated', 'expired'].includes(attempt?.status)) return 'completed'
    if (attempt?.status === 'in_progress') return 'in_progress'
    if (exam.scheduledAt && examScheduleDate(exam.scheduledAt) > new Date()) return 'upcoming'
    return ['active', 'scheduled'].includes(exam.status) ? 'active' : 'upcoming'
  }

  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Loading exams…</p>
    </div>
  )

  if (isTeacher) {
    const scored = visibleTeacherResults.filter(result => result.status === 'completed' && result.percentage != null)
    const average = scored.length ? scored.reduce((sum, result) => sum + Number(result.percentage), 0) / scored.length : null
    return (
      <div className="teacher-question-bank page-container teacher-exam-results-page">
        <div className="page-header">
          <div>
            <div className="teacher-eyebrow"><BarChart3 size={13} /><span>TEACHING / ASSESSMENT</span></div>
            <h1 className="page-title">Assessments &amp; Results</h1>
            <p className="page-subtitle">Manage private drafts, publish assessments, and review actual student results.</p>
          </div>
          <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
            <button className="teacher-outline-btn" onClick={() => navigate('/exams/create')}><Wand2 size={15} /> Create assessment</button>
            <button className="teacher-primary-btn" onClick={downloadTeacherResults}><Download size={15} /> Export CSV</button>
          </div>
        </div>
        <TeacherAssessments />
        <div className="teacher-results-summary">
          <div className="teacher-panel"><span>Completed submissions</span><strong>{visibleTeacherResults.filter(result => result.status === 'completed').length}</strong></div>
          <div className="teacher-panel"><span>Average score</span><strong>{average == null ? '—' : average.toFixed(1) + '%'}</strong></div>
          <div className="teacher-panel"><span>Subjects covered</span><strong>{new Set(visibleTeacherResults.map(result => result.subjectId)).size}</strong></div>
        </div>
        <section className="teacher-panel teacher-results-panel">
          <div className="teacher-panel-heading">
            <div><h2><ClipboardList size={17} /> Student scores</h2><p>Filter results by subject to review performance.</p></div>
            <select className="form-input teacher-results-filter" value={selectedSubjectId} onChange={event => setSelectedSubjectId(event.target.value)}>
              <option value="all">All subjects</option>
              {teacherSubjects.map(subject => <option key={subject.id} value={subject.id}>{subject.name}</option>)}
            </select>
          </div>
          {visibleTeacherResults.length ? (
            <div className="teacher-results-table-wrap">
              <table className="teacher-results-table">
                <thead><tr><th>Student</th><th>Subject</th><th>Exam</th><th>Score</th><th>Percentage</th><th>Status</th></tr></thead>
                <tbody>{visibleTeacherResults.map(result => <tr key={result.attemptId}>
                  <td><strong>{result.studentName}</strong></td><td>{result.subjectName}</td><td>{result.examTitle}</td>
                  <td>{result.status === 'completed' && result.totalMarks != null ? `${result.score}/${result.totalMarks}` : '—'}</td><td><strong>{result.status === 'completed' && result.percentage != null ? Number(result.percentage).toFixed(1) + '%' : '—'}</strong></td>
                  <td><span className="status-badge success">{result.status || 'completed'}</span></td>
                </tr>)}</tbody>
              </table>
            </div>
          ) : <div className="teacher-empty"><ClipboardList size={25} /><span>No student submissions found for this subject.</span></div>}
        </section>
      </div>
    )
  }

  const grouped = {
    active: exams.filter(e => ['active', 'in_progress'].includes(getExamStatus(e))),
    completed: exams.filter(e => getExamStatus(e) === 'completed'),
    upcoming: exams.filter(e => getExamStatus(e) === 'upcoming'),
  }

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">
            <ClipboardList size={26} />
            Examinations
          </h1>
          <p className="page-subtitle">Timed assessments to test your knowledge</p>
        </div>
        <div className="stats-chip">
          <Award size={16} />
          <span>{grouped.completed.length} / {exams.length} Completed</span>
        </div>
      </div>

      {exams.length === 0 ? (
        <div className="empty-state">
          <ClipboardList size={48} />
          <h3>No exams available</h3>
          <p>Check back later for upcoming assessments</p>
        </div>
      ) : (
        <>
          {grouped.active.length > 0 && (
            <section style={{ marginBottom: '2rem' }}>
              <h2 className="section-heading">Available Exams</h2>
              <div className="exam-grid">
                {grouped.active.map(exam => {
                  const status = getExamStatus(exam)
                  const s = statusBadge[status] || statusBadge.active
                  return (
                    <div key={exam.id} className="exam-card">
                      <div className="exam-card-header">
                        <div className="exam-icon-wrap">
                          <ClipboardList size={20} />
                        </div>
                        {exam.isProctored && (
                          <div className="proctor-badge">
                            <Shield size={11} />
                            <span>Monitored</span>
                          </div>
                        )}
                      </div>
                      <h3 className="exam-card-title">{exam.title}</h3>
                      <p className="exam-card-desc">{exam.description}</p>
                      <div className="exam-meta">
                        <span><Clock size={13} /> {exam.durationMinutes} min</span>
                        <span><Award size={13} /> {exam.totalMarks} marks</span>
                      </div>
                      <div className="exam-card-footer">
                        <span className="status-badge" style={{ backgroundColor: s.bg, color: s.text }}>
                          <s.icon size={11} />
                          {s.label}
                        </span>
                        <button
                          className="btn-take-exam"
                          onClick={() => navigate(`/exams/${exam.id}/take`)}
                        >
                          {status === 'in_progress' ? 'Resume' : 'Start Exam'}
                          <ChevronRight size={14} />
                        </button>
                      </div>
                    </div>
                  )
                })}
              </div>
            </section>
          )}

          {grouped.upcoming.length > 0 && <section><h2 className="section-heading">Not available yet</h2><div className="exam-grid">{grouped.upcoming.map(exam => <div key={exam.id} className="exam-card"><h3 className="exam-card-title">{exam.title}</h3><p>{exam.scheduledAt ? examScheduleDate(exam.scheduledAt).toLocaleString() : 'Not open for attempts'}</p></div>)}</div></section>}
          {grouped.completed.length > 0 && (
            <section>
              <h2 className="section-heading">Completed Exams</h2>
              <div className="exam-grid">
                {grouped.completed.map(exam => {
                  const attempt = attempts[exam.id]
                  const isPassed = attempt?.percentage >= 50
                  return (
                    <div key={exam.id} className="exam-card exam-card--completed">
                      <div className="exam-card-header">
                        <div className="exam-icon-wrap" style={{ backgroundColor: 'var(--success-bg)', color: 'var(--success)' }}>
                          <CheckCircle2 size={20} />
                        </div>
                      </div>
                      <h3 className="exam-card-title">{exam.title}</h3>
                      {attempt && (
                        <div className="score-display">
                          <span className="score-big" style={{ color: isPassed ? 'var(--success)' : 'var(--danger)' }}>
                            {attempt.status === "completed" ? attempt.score : attempt.status === "expired" ? "Expired" : "Terminated"}{attempt.status === "completed" && attempt.totalMarks != null ? "/" + attempt.totalMarks : ""}
                          </span>
                          {attempt.status === "completed" && attempt.percentage != null && <span className="score-pct">({attempt.percentage.toFixed(1)}%)</span>}
                        </div>
                      )}
                      <div className="exam-card-footer">
                        <span className="status-badge" style={{ backgroundColor: 'var(--success-bg)', color: 'var(--success-text)' }}>
                          <CheckCircle2 size={11} /> Completed
                        </span>
                        {attempt && (
                          <button
                            className="btn-take-exam btn-secondary"
                            onClick={() => navigate(`/exams/result/${attempt.id}`)}
                          >
                            View Results <ChevronRight size={14} />
                          </button>
                        )}
                      </div>
                    </div>
                  )
                })}
              </div>
            </section>
          )}
        </>
      )}
    </div>
  )
}
