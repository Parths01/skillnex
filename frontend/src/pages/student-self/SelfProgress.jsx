import { createElement, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getProgressOverview, getSubjects, getMyExamAttempts } from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import { TrendingUp, CheckCircle2, Award, BarChart2, BookOpen, ClipboardList } from 'lucide-react'

const SUBJECT_COLORS = ['#4F46E5', '#7C3AED', '#0EA5E9', '#059669']

export default function SelfProgress() {
  const { user } = useAuth()
  const [overview, setOverview]   = useState(null)
  const [attempts, setAttempts]   = useState([])
  const [subjects, setSubjects]   = useState([])
  const [loading, setLoading]     = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getProgressOverview(user.id),
      getMyExamAttempts(user.id),
      getSubjects(),
    ])
      .then(([ovR, attR, subR]) => {
        setOverview(ovR.data)
        setAttempts(attR.data || [])
        setSubjects(subR.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading your analytics…</p></div>

  const overall = Math.round(overview?.overallCompletionPercentage || overview?.overallProgress || 0)
  const completedAttempts = attempts.filter(a => a.status === 'completed' || a.status === 'submitted')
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

      {/* ── Top Stats ── */}
      <div className="stats-grid">
        {[
          { label: 'Overall Completion',  value: overview ? `${overall}%` : '—',         icon: TrendingUp,    color: '#4F46E5' },
          { label: 'Exams Completed',     value: completedExams,         icon: ClipboardList, color: '#059669' },
          { label: 'Average Exam Score',  value: `${avgScore}`,          icon: Award,         color: '#D97706' },
          { label: 'Topic Streak (UTC)',  value: overview ? `${overview.studyStreakDays ?? 0}d` : '—', icon: BarChart2, color: '#0EA5E9' },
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
        {attempts.length === 0 ? (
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
