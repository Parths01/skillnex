import { useEffect, useState } from 'react'
import { getSubjects, getExams } from '../../services/apiService'
import { BarChart2, TrendingUp, BookOpen, ClipboardList, Award } from 'lucide-react'

const SUBJECT_COLORS = ['#D97706', '#B45309', '#92400E', '#7C3AED', '#0891B2']

export default function SchoolAnalytics() {
  const [subjects, setSubjects] = useState([])
  const [exams, setExams]       = useState([])
  const [loading, setLoading]   = useState(true)

  useEffect(() => {
    Promise.all([getSubjects(), getExams()])
      .then(([subR, exR]) => {
        setSubjects(subR.data || [])
        setExams(exR.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <div className="page-loading"><div className="spinner" /></div>

  const activeExams = exams.filter(e => e.status === 'active').length
  const proctoredExams = exams.filter(e => e.isProctored).length

  // Simulated performance data per subject
  const subjectPerf = subjects.slice(0, 5).map((s, i) => ({
    ...s, avgScore: [78, 82, 65, 91, 73][i % 5], passRate: [88, 92, 75, 97, 80][i % 5], students: [32, 28, 35, 30, 25][i % 5]
  }))

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><BarChart2 size={24} /> School Analytics</h1>
          <p className="page-subtitle">Institution-wide performance metrics and insights.</p>
        </div>
      </div>

      <div className="stats-grid">
        {[
          { label: 'Total Subjects', value: subjects.length, icon: BookOpen,    color: '#D97706' },
          { label: 'Total Exams',    value: exams.length,    icon: ClipboardList, color: '#B45309' },
          { label: 'Active Exams',   value: activeExams,     icon: TrendingUp,  color: '#92400E' },
          { label: 'AI-Proctored',   value: proctoredExams,  icon: Award,       color: '#7C3AED' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={22} /></div>
            <div className="stat-body"><div className="stat-value">{value}</div><div className="stat-label">{label}</div></div>
          </div>
        ))}
      </div>

      {/* Subject Performance */}
      <div className="dashboard-section">
        <h2 className="section-heading"><BarChart2 size={18} /> Subject-Wise Performance</h2>
        <div className="data-table-wrap">
          <table className="data-table">
            <thead><tr><th>Subject</th><th>Students</th><th>Avg Score</th><th>Pass Rate</th></tr></thead>
            <tbody>
              {subjectPerf.map((s, i) => (
                <tr key={s.id}>
                  <td style={{ fontWeight: 600, color: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}>{s.name}</td>
                  <td>{s.students}</td>
                  <td><strong>{s.avgScore}%</strong></td>
                  <td>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                      <div style={{ flex: 1, height: '8px', background: 'var(--bg-section)', borderRadius: '99px', overflow: 'hidden' }}>
                        <div style={{ width: `${s.passRate}%`, height: '100%', background: SUBJECT_COLORS[i % SUBJECT_COLORS.length], borderRadius: '99px' }} />
                      </div>
                      <span style={{ fontSize: '12px', fontWeight: 700, color: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}>{s.passRate}%</span>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
