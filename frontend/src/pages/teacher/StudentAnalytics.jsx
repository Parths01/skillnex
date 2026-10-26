import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSubjects, getExams, getTeacherExamResults } from '../../services/apiService'
import {
  ArrowUpRight, BarChart3, BookOpen, CheckCircle2, ClipboardList,
  Download, FileQuestion, Users
} from 'lucide-react'
import * as XLSX from 'xlsx'

const SUBJECT_COLORS = ['#059669', '#2563EB', '#7C3AED', '#D97706', '#F43F5E']

function percentage(value) {
  return `${Number(value || 0).toFixed(1)}%`
}

export default function StudentAnalytics() {
  const { user } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [results, setResults] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!user?.id) return
    Promise.all([getSubjects(), getExams(), getTeacherExamResults(user.id)])
      .then(([subjectsResponse, examsResponse, resultsResponse]) => {
        setSubjects((subjectsResponse.data || []).filter(subject => subject.teacherId === user.id))
        setExams((examsResponse.data || []).filter(exam => exam.createdBy === user.id))
        setResults(resultsResponse.data || [])
      })
      .catch(() => setError('Analytics could not be loaded. Please try again.'))
      .finally(() => setLoading(false))
  }, [user])

  const subjectStats = useMemo(() => subjects.map((subject, index) => {
    const subjectResults = results.filter(result => String(result.subjectId) === String(subject.id))
    const average = subjectResults.length
      ? subjectResults.reduce((sum, result) => sum + Number(result.percentage || 0), 0) / subjectResults.length
      : 0
    const passed = subjectResults.filter(result => Number(result.percentage || 0) >= 50).length
    return {
      ...subject,
      submissions: subjectResults.length,
      students: new Set(subjectResults.map(result => result.studentId)).size,
      average,
      passRate: subjectResults.length ? (passed * 100) / subjectResults.length : 0,
      color: SUBJECT_COLORS[index % SUBJECT_COLORS.length],
    }
  }), [subjects, results])

  const average = results.length
    ? results.reduce((sum, result) => sum + Number(result.percentage || 0), 0) / results.length
    : 0
  const passRate = results.length
    ? results.filter(result => Number(result.percentage || 0) >= 50).length * 100 / results.length
    : 0
  const students = new Set(results.map(result => result.studentId)).size

  const exportResults = () => {
    const rows = results.map(result => ({
      Student: result.studentName,
      Subject: result.subjectName,
      Exam: result.examTitle,
      Score: result.score,
      'Total Marks': result.totalMarks,
      'Percentage (%)': result.percentage,
      Status: result.status,
    }))
    const worksheet = XLSX.utils.json_to_sheet(rows.length ? rows : [{ Message: 'No student submissions yet' }])
    const workbook = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Analytics')
    XLSX.writeFile(workbook, `skillnex-teacher-analytics-${new Date().toISOString().slice(0, 10)}.xlsx`)
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading analytics…</p></div>

  return (
    <div className="teacher-workspace teacher-analytics-page">
      <div className="teacher-workspace-header">
        <div>
          <div className="teacher-eyebrow"><BarChart3 size={14} /> Teaching workspace <span>/</span> Analytics</div>
          <h1>Student analytics</h1>
          <p>Track learner performance across your subjects and assessments.</p>
        </div>
        <div className="teacher-header-actions">
          <button className="teacher-outline-btn" onClick={exportResults}><Download size={15} /> Export results</button>
          <Link to="/exams" className="teacher-primary-btn"><ClipboardList size={15} /> View exams</Link>
        </div>
      </div>

      {error && <div className="teacher-analytics-error" role="alert">{error}</div>}

      <div className="teacher-kpi-grid">
        {[
          { label: 'Submissions', value: results.length, note: 'Completed attempts', icon: ClipboardList, tone: 'green' },
          { label: 'Average score', value: percentage(average), note: 'Across all subjects', icon: BarChart3, tone: 'blue' },
          { label: 'Pass rate', value: percentage(passRate), note: '50% or above', icon: CheckCircle2, tone: 'purple' },
          { label: 'Students reached', value: students, note: 'Unique learners', icon: Users, tone: 'orange' },
        ].map(stat => {
          const Icon = stat.icon
          return <div className="teacher-kpi" key={stat.label}><div className={`teacher-kpi-icon ${stat.tone}`}><Icon size={18} /></div><span>{stat.label}</span><strong>{stat.value}</strong><small>{stat.note}</small></div>
        })}
      </div>

      <div className="teacher-grid teacher-grid-main">
        <section className="teacher-panel">
          <div className="teacher-panel-heading"><div><h2><BarChart3 size={17} /> Subject performance</h2><p>Average scores and pass rates from student submissions.</p></div></div>
          {subjectStats.length ? <div className="teacher-analytics-subject-list">{subjectStats.map(subject => (
            <div className="teacher-analytics-subject" key={subject.id}>
              <div className="teacher-analytics-subject-heading"><span className="teacher-analytics-dot" style={{ background: subject.color }} /><strong>{subject.name}</strong><small>{subject.submissions} submissions · {subject.students} students</small><b>{percentage(subject.average)}</b></div>
              <div className="teacher-analytics-bar"><span style={{ width: `${Math.min(subject.average, 100)}%`, background: subject.color }} /></div>
              <small className="teacher-analytics-pass">{percentage(subject.passRate)} pass rate</small>
            </div>
          ))}</div> : <div className="teacher-empty"><BookOpen size={25} /><span>No subjects assigned yet</span><Link to="/subjects">Open subjects</Link></div>}
        </section>

        <section className="teacher-panel">
          <div className="teacher-panel-heading"><div><h2><FileQuestion size={17} /> Assessment snapshot</h2><p>Current teacher-owned assessment activity.</p></div></div>
          <div className="teacher-analytics-snapshot">
            <div><span>My exams</span><strong>{exams.length}</strong></div>
            <div><span>Active exams</span><strong>{exams.filter(exam => exam.status === 'active').length}</strong></div>
            <div><span>Subjects covered</span><strong>{new Set(exams.map(exam => exam.subjectId)).size}</strong></div>
          </div>
          {!exams.length && <div className="teacher-empty"><ClipboardList size={25} /><span>Create an exam to start collecting results.</span><Link to="/exams/create">Create exam</Link></div>}
        </section>
      </div>

      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><Users size={17} /> Recent student results</h2><p>Latest submissions across your assessments.</p></div><Link to="/exams" className="teacher-panel-link">View all <ArrowUpRight size={13} /></Link></div>
        {results.length ? <div className="teacher-results-table-wrap"><table className="teacher-results-table"><thead><tr><th>Student</th><th>Subject</th><th>Exam</th><th>Score</th><th>Percentage</th><th>Status</th></tr></thead><tbody>{results.slice(0, 8).map(result => <tr key={result.attemptId}><td><strong>{result.studentName}</strong></td><td>{result.subjectName}</td><td>{result.examTitle}</td><td>{result.score}/{result.totalMarks}</td><td><strong>{percentage(result.percentage)}</strong></td><td><span className="status-badge success">{result.status || 'completed'}</span></td></tr>)}</tbody></table></div> : <div className="teacher-empty"><BarChart3 size={25} /><span>Analytics will appear after students submit an exam.</span><Link to="/exams/create">Create your first exam</Link></div>}
      </section>
    </div>
  )
}
