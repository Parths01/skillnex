import { createElement, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getProgressOverview, getSubjects, getMyExamAttempts } from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import { useCurriculumProgress } from '../../components/ui/useCurriculumProgress'
import CurriculumRecommendations from '../../components/ui/CurriculumRecommendations'
import { TrendingUp, CheckCircle2, Award, BarChart2, BookOpen, ClipboardList } from 'lucide-react'

const SUBJECT_COLORS = ['var(--studio-chart-1)', 'var(--studio-chart-2)', 'var(--studio-chart-3)', 'var(--studio-chart-4)']

export default function SelfProgress() {
  const { user } = useAuth()
  const curriculum = useCurriculumProgress()
  const [overview, setOverview]   = useState(null)
  const [attempts, setAttempts]   = useState(null)
  const [subjects, setSubjects]   = useState([])
  const [loading, setLoading]     = useState(true)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    if (!user?.id) return
    let active = true
    Promise.allSettled([
      getProgressOverview(user.id),
      getMyExamAttempts(user.id),
      getSubjects(),
    ])
      .then(([ovR, attR, subR]) => {
        if (!active) return
        setOverview(ovR.status === 'fulfilled' ? ovR.value.data : null)
        setAttempts(attR.status === 'fulfilled' && Array.isArray(attR.value.data) ? attR.value.data : null)
        setSubjects(subR.status === 'fulfilled' && Array.isArray(subR.value.data) ? subR.value.data : [])
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [user?.id, retry])

  const records = curriculum.records
  const chaptersCompleted = records.filter(item => item.completed).length
  const practiceAttempts = records.reduce((total, item) => total + item.attempts, 0)
  const practiceCorrect = records.reduce((total, item) => total + item.correctAnswers, 0)
  const practiceQuestions = records.reduce((total, item) => total + item.totalQuestions, 0)

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading your analytics…</p></div>

  const overall = Math.round(overview?.overallCompletionPercentage || overview?.overallProgress || 0)
  const completedAttempts = (attempts || []).filter(a => a.status === 'completed' || a.status === 'submitted')
  const completedExams = completedAttempts.length
  const scoredAttempts = completedAttempts.filter(a => typeof a.score === 'number')
  const avgScore = scoredAttempts.length > 0
    ? Math.round(scoredAttempts.reduce((sum, a) => sum + a.score, 0) / scoredAttempts.length)
    : '—'

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><TrendingUp size={24} /> My Progress</h1>
          <p className="page-subtitle">Track your learning milestones and exam performance over time.</p>
        </div>
      </div>

      <section className="curriculum-panel" aria-label="Study library progress">
        <h2><BookOpen size={20} aria-hidden="true" /> Study library progress</h2>
        {curriculum.loading ? <p role="status">Loading chapter milestones…</p> : curriculum.error ? <div role="alert"><p>Chapter progress could not be loaded.</p><button type="button" className="btn-outline" onClick={curriculum.reload}>Reload progress</button></div> :
          <>
            <p className="curriculum-muted">Library milestones are separate from teacher-assigned topics and graded exams. Practice results are your own self-assessments, not official marks.</p>
            {!records.length ? <p>No chapter milestones have been recorded yet. <Link to="/curriculum" className="curriculum-back">Explore the study library</Link></p> :
              <div className="curriculum-progress-list">
                <div className="curriculum-progress-entry"><div><strong>Completed chapters</strong><span className="curriculum-muted">Marked complete by you</span></div><strong>{chaptersCompleted}</strong></div>
                <div className="curriculum-progress-entry"><div><strong>Practice attempts</strong><span className="curriculum-muted">Across all recorded chapters</span></div><strong>{practiceAttempts}</strong></div>
                <div className="curriculum-progress-entry"><div><strong>Self-rated correct answers</strong><span className="curriculum-muted">{practiceQuestions ? `${practiceCorrect} of ${practiceQuestions} questions across all attempts` : 'No practice recorded yet'}</span></div><strong>{practiceQuestions ? `${Math.round(practiceCorrect / practiceQuestions * 100)}%` : '—'}</strong></div>
              </div>}
          </>}
      </section>
      <CurriculumRecommendations />
      {(!overview || attempts === null) && <div role="alert" className="curriculum-panel"><p>Some assigned-subject or exam data is temporarily unavailable.</p><button type="button" className="btn-outline" onClick={() => { setLoading(true); setRetry(value => value + 1) }}>Retry assigned learning progress</button></div>}
      <h2>Assigned learning and exams</h2>
      {/* ── Top Stats ── */}
      <div className="stats-grid">
        {[
          { label: 'Overall Completion',  value: overview ? `${overall}%` : '—',         icon: TrendingUp,    color: 'var(--studio-chart-1)' },
          { label: 'Exams Completed',     value: attempts === null ? '—' : completedExams,         icon: ClipboardList, color: 'var(--studio-chart-2)' },
          { label: 'Average Exam Score',  value: `${avgScore}`,          icon: Award,         color: 'var(--studio-chart-3)' },
          { label: 'Topic Streak (UTC)',  value: overview ? `${overview.studyStreakDays ?? 0}d` : '—', icon: BarChart2, color: 'var(--studio-chart-4)' },
        ].map(item => (
          <div key={item.label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color: item.color }}>{createElement(item.icon, { size: 22 })}</div>
            <div className="stat-body">
              <div className="stat-value">{item.value}</div>
              <div className="stat-label">{item.label}</div>
            </div>
          </div>
        ))}
      </div>

      {/* ── Subject Breakdown ── */}
      <div className="dashboard-section">
        <div className="section-header">
          <h2 className="section-heading"><BarChart2 size={18} /> Subject Performance</h2>
        </div>
        <div className="progress-list">
          {!overview && <p>Progress could not be loaded. Please try again later.</p>}
          {overview && !overview.subjectProgress?.length && <p>No subject progress recorded yet.</p>}
          {(overview?.subjectProgress || []).map((s, i) => {
            const name = subjects.find(subject => subject.id === s.subjectId)?.name || `Subject #${s.subjectId}`
            const color = SUBJECT_COLORS[i % SUBJECT_COLORS.length]
            const pct   = Math.round(s.completionPercentage || 0)
            return (
              <div key={s.subjectId || i} className="progress-item">
                <div className="progress-item-header">
                  <span className="progress-subject-name" style={{ color }}>{name}</span>
                  <span className="progress-pct">{pct}%</span>
                </div>
                <div className="progress-track">
                  <div className="progress-fill" style={{ width: `${pct}%`, background: color }} />
                </div>
                <div className="progress-meta">
                  <CheckCircle2 size={12} color="var(--success)" />
                  <span>{s.topicsCompleted}/{s.totalTopics} topics completed</span>
                </div>
              </div>
            )
          })}
        </div>
      </div>

      {/* ── Exam Attempt History ── */}
      <div className="dashboard-section">
        <div className="section-header">
          <h2 className="section-heading"><ClipboardList size={18} /> Exam History</h2>
          <Link to="/exams" className="section-link">View exams</Link>
        </div>
        {attempts === null ? <div role="alert">Exam history unavailable.</div> : attempts.length === 0 ? (
          <div className="section-empty"><ClipboardList size={36} /><p>No exams taken yet.</p></div>
        ) : (
          <div className="data-table-wrap">
            <table className="data-table">
              <thead>
                <tr><th>Exam</th><th>Score</th><th>Status</th><th>Date</th></tr>
              </thead>
              <tbody>
                {attempts.map(a => (
                  <tr key={a.id}>
                    <td>Exam #{a.examId}</td>
                    <td><strong style={{ color: 'var(--primary)' }}>{a.score ?? '—'}</strong></td>
                    <td>
                      <span className={`status-badge ${a.status === 'completed' ? 'success' : 'warning'}`}>
                        {a.status}
                      </span>
                    </td>
                    <td>{a.completedAt ? new Date(a.completedAt).toLocaleDateString() : '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}
