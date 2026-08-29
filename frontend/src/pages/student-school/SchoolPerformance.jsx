import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSubjects, getExams, getNotifications, getMyExamAttempts } from '../../services/apiService'
import {
  TrendingUp, BarChart2, CheckCircle2, ClipboardList, BookOpen,
  ChevronRight, Award, Clock, ArrowRight
} from 'lucide-react'

const SUBJECT_COLORS = ['#0891B2', '#0F766E', '#7C3AED', '#059669']

export default function SchoolPerformance() {
  const { user } = useAuth()
  const [subjects, setSubjects]   = useState([])
  const [attempts, setAttempts]   = useState([])
  const [loading, setLoading]     = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([getSubjects(), getMyExamAttempts(user.id)])
      .then(([subR, attR]) => {
        setSubjects(subR.data || [])
        setAttempts(attR.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading performance data…</p></div>

  const completedAttempts = attempts.filter(a => a.status === 'completed')
  const avgScore = completedAttempts.length > 0
    ? Math.round(completedAttempts.reduce((s, a) => s + (a.score || 0), 0) / completedAttempts.length)
    : 0

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><TrendingUp size={24} /> My Performance</h1>
          <p className="page-subtitle">Subject-wise performance analysis and exam history.</p>
        </div>
      </div>

      <div className="stats-grid">
        {[
          { label: 'Exams Completed', value: completedAttempts.length, icon: ClipboardList, color: '#0891B2' },
          { label: 'Average Score',   value: `${avgScore}`,             icon: Award,         color: '#D97706' },
          { label: 'Subjects',        value: subjects.length,           icon: BookOpen,      color: '#7C3AED' },
          { label: 'Best Score',      value: completedAttempts.length > 0 ? Math.max(...completedAttempts.map(a => a.score || 0)) : '—', icon: TrendingUp, color: '#059669' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={22} /></div>
            <div className="stat-body"><div className="stat-value">{value}</div><div className="stat-label">{label}</div></div>
          </div>
        ))}
      </div>

      {/* ── Subject Performance Bars ── */}
      <div className="dashboard-section">
        <h2 className="section-heading"><BarChart2 size={18} /> Subject Performance</h2>
        <div className="progress-list">
          {subjects.slice(0, 5).map((s, i) => {
            const pct = [75, 60, 45, 80, 55][i] || 50
            return (
              <div key={s.id} className="progress-item">
                <div className="progress-item-header">
                  <span className="progress-subject-name" style={{ color: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}>{s.name}</span>
                  <span className="progress-pct">{pct}%</span>
                </div>
                <div className="progress-track">
                  <div className="progress-fill" style={{ width: `${pct}%`, background: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }} />
                </div>
              </div>
            )
          })}
        </div>
      </div>

      {/* ── Exam History ── */}
      <div className="dashboard-section">
        <div className="section-header">
          <h2 className="section-heading"><ClipboardList size={18} /> Exam History</h2>
          <Link to="/exams" className="section-link">All exams <ChevronRight size={14} /></Link>
        </div>
        {completedAttempts.length === 0 ? (
          <div className="section-empty"><ClipboardList size={36} /><p>No completed exams yet.</p></div>
        ) : (
          <div className="data-table-wrap">
            <table className="data-table">
              <thead><tr><th>Exam</th><th>Score</th><th>Status</th><th>Date</th></tr></thead>
              <tbody>
                {completedAttempts.map(a => (
                  <tr key={a.id}>
                    <td>Exam #{a.examId}</td>
                    <td><strong style={{ color: 'var(--primary)' }}>{a.score ?? '—'}</strong></td>
                    <td><span className="status-badge success">Completed</span></td>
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
