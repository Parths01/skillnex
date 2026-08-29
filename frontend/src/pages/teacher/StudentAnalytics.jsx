import { useEffect, useState } from 'react'
import { useAuth } from '../../context/AuthContext'
import { getSubjects, getExams } from '../../services/apiService'
import { BarChart2, TrendingUp, Users, ClipboardList, BookOpen, Award } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'

const SUBJECT_COLORS = ['#059669', '#0891B2', '#7C3AED', '#D97706', '#F43F5E']

export default function StudentAnalytics() {
  const { user } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [exams, setExams]       = useState([])
  const [loading, setLoading]   = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([getSubjects(), getExams()])
      .then(([subR, exR]) => {
        setSubjects((subR.data || []).filter(s => s.teacherId === user.id))
        setExams((exR.data || []).filter(e => e.createdBy === user.id))
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading analytics…</p></div>

  // Simulated per-subject performance data
  const subjectStats = subjects.map((s, i) => ({
    ...s,
    avgScore: [78, 82, 65, 91, 73][i % 5],
    students: [32, 28, 35, 30, 25][i % 5],
    passRate: [88, 92, 75, 97, 80][i % 5],
  }))

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><BarChart2 size={24} /> Analytics</h1>
          <p className="page-subtitle">Student performance, exam results, and class insights.</p>
        </div>
      </div>

      <div className="stats-grid">
        {[
          { label: 'My Subjects',  value: subjects.length, icon: BookOpen,    color: '#059669' },
          { label: 'My Exams',     value: exams.length,    icon: ClipboardList, color: '#0891B2' },
          { label: 'Active Exams', value: exams.filter(e => e.status === 'active').length, icon: TrendingUp, color: '#D97706' },
          { label: 'Proctored',    value: exams.filter(e => e.isProctored).length, icon: Award, color: '#7C3AED' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={22} /></div>
            <div className="stat-body"><div className="stat-value">{value}</div><div className="stat-label">{label}</div></div>
          </div>
        ))}
      </div>

      {/* Subject performance bars */}
      {subjects.length === 0 ? (
        <EmptyState icon={BarChart2} title="No analytics data" message="Analytics will appear once you have assigned subjects and exams." />
      ) : (
        <>
          <div className="dashboard-section">
            <h2 className="section-heading"><BarChart2 size={18} /> Subject Performance Overview</h2>
            <div className="data-table-wrap">
              <table className="data-table">
                <thead>
                  <tr><th>Subject</th><th>Students</th><th>Avg Score</th><th>Pass Rate</th><th>Trend</th></tr>
                </thead>
                <tbody>
                  {subjectStats.map((s, i) => (
                    <tr key={s.id}>
                      <td style={{ fontWeight: 600, color: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}>{s.name}</td>
                      <td>{s.students}</td>
                      <td><strong>{s.avgScore}%</strong></td>
                      <td>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                          <div style={{ flex: 1, height: '6px', background: 'var(--bg-section)', borderRadius: '99px', overflow: 'hidden' }}>
                            <div style={{ width: `${s.passRate}%`, height: '100%', background: SUBJECT_COLORS[i % SUBJECT_COLORS.length], borderRadius: '99px' }} />
                          </div>
                          <span style={{ fontSize: '12px', fontWeight: 600, minWidth: '36px' }}>{s.passRate}%</span>
                        </div>
                      </td>
                      <td><span className="status-badge success">↑ Improving</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="dashboard-section">
            <h2 className="section-heading"><ClipboardList size={18} /> Exam Summary</h2>
            {exams.length === 0 ? (
              <EmptyState icon={ClipboardList} title="No exams created yet" message="Create exams to see results here." />
            ) : (
              <div className="data-table-wrap">
                <table className="data-table">
                  <thead><tr><th>Exam</th><th>Duration</th><th>Marks</th><th>Proctored</th><th>Status</th></tr></thead>
                  <tbody>
                    {exams.map(e => (
                      <tr key={e.id}>
                        <td style={{ fontWeight: 600 }}>{e.title}</td>
                        <td>{e.durationMinutes} min</td>
                        <td>{e.totalMarks}</td>
                        <td>{e.isProctored ? <span className="status-badge" style={{ background: 'rgba(124,58,237,0.12)', color: '#7C3AED' }}>AI Proctored</span> : '—'}</td>
                        <td><span className={`status-badge ${e.status === 'active' ? 'success' : 'warning'}`}>{e.status}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  )
}
