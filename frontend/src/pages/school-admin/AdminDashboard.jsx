import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSchools, getClasses, getSubjects, getExams, getNotifications } from '../../services/apiService'
import {
  Building2, Users, BookOpen, ClipboardList, BarChart2,
  TrendingUp, AlertTriangle, CheckCircle2, ChevronRight,
  GraduationCap, Activity, School, ArrowRight, Layers
} from 'lucide-react'

export default function AdminDashboard() {
  const { user, userFullName } = useAuth()
  const [schools, setSchools]   = useState([])
  const [classes, setClasses]   = useState([])
  const [subjects, setSubjects] = useState([])
  const [exams, setExams]       = useState([])
  const [unread, setUnread]     = useState(0)
  const [loading, setLoading]   = useState(true)

  useEffect(() => {
    if (!user?.id) return
    getSchools()
      .then(async schoolsRes => {
        const s = schoolsRes.data || []
        setSchools(s)
        // Fetch classes for each school
        const classPromises = s.map(school => getClasses(school.id).then(r => r.data || []).catch(() => []))
        const allClasses = (await Promise.all(classPromises)).flat()
        setClasses(allClasses)
        return allClasses
      })
      .catch(() => {})

    Promise.all([getSubjects(), getExams(), getNotifications(user.id)])
      .then(([subR, exR, notR]) => {
        setSubjects(subR.data || [])
        setExams(exR.data || [])
        setUnread((notR.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const first = (userFullName || 'Admin').split(' ')[0]
  const activeExams = exams.filter(e => e.status === 'active')

  return (
    <div className="page-container">

      {/* ── Admin Hero ── */}
      <div className="role-hero hero-school-admin">
        <div className="role-hero-content">
          <div className="role-hero-eyebrow">
            <Building2 size={14} /> School Administration
          </div>
          <h1 className="role-hero-title">Welcome back,<br />{first}! 🏛️</h1>
          <p className="role-hero-sub">
            {loading ? 'Loading institution data…'
              : `${schools.length} school${schools.length !== 1 ? 's' : ''}, ${classes.length} class${classes.length !== 1 ? 'es' : ''}, ${subjects.length} subjects, ${activeExams.length} active exams.`}
          </p>
          <div className="role-hero-actions">
            <Link to="/school-admin" className="hero-btn-primary"><School size={15} /> Manage Institution</Link>
            <Link to="/school-analytics" className="hero-btn-ghost"><BarChart2 size={15} /> View Analytics</Link>
          </div>
        </div>
        <div className="hero-school-badge">
          <Building2 size={60} color="rgba(255,255,255,0.25)" />
        </div>
      </div>

      {/* ── KPI Stats ── */}
      <div className="stats-grid">
        {[
          { label: 'Schools',       value: loading ? '…' : schools.length,  icon: Building2,   color: '#D97706', sub: 'Registered' },
          { label: 'Classes',       value: loading ? '…' : classes.length,  icon: Layers,      color: '#B45309', sub: 'Active classes' },
          { label: 'Subjects',      value: loading ? '…' : subjects.length, icon: BookOpen,    color: '#92400E', sub: 'Curriculum items' },
          { label: 'Active Exams',  value: loading ? '…' : activeExams.length, icon: ClipboardList, color: '#7C3AED', sub: 'Ongoing assessments' },
        ].map(({ label, value, icon: Icon, color, sub }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={22} /></div>
            <div className="stat-body">
              <div className="stat-value">{value}</div>
              <div className="stat-label">{label}</div>
              <div className="stat-sub">{sub}</div>
            </div>
          </div>
        ))}
      </div>

      {/* ── Management Panels ── */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(260px, 1fr))', gap: '16px', marginBottom: '24px' }}>
        {[
          { to: '/school-admin',     icon: Building2,     title: 'Classes & Structure', desc: 'Manage classes and academic year setup.', color: '#D97706' },
          { to: '/manage-students',  icon: Users,         title: 'Student Management',  desc: 'View, enroll, and manage student profiles.', color: '#B45309' },
          { to: '/manage-teachers',  icon: GraduationCap, title: 'Teacher Management',  desc: 'Assign teachers to classes and subjects.', color: '#92400E' },
          { to: '/school-analytics', icon: BarChart2,     title: 'Performance Analytics', desc: 'School-wide charts and performance data.', color: '#7C3AED' },
        ].map(({ to, icon: Icon, title, desc, color }) => (
          <Link key={to} to={to} className="admin-panel-card" style={{ '--panel-color': color }}>
            <div style={{ width: '44px', height: '44px', borderRadius: 'var(--radius-md)', background: `${color}18`, display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: '12px' }}>
              <Icon size={22} color={color} />
            </div>
            <div style={{ fontWeight: 700, fontSize: '15px', color: 'var(--text-main)', marginBottom: '6px' }}>{title}</div>
            <p style={{ fontSize: '13px', color: 'var(--text-muted)', flex: 1, lineHeight: 1.5 }}>{desc}</p>
            <div style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '13px', fontWeight: 600, color, marginTop: '10px' }}>
              Open <ArrowRight size={13} />
            </div>
          </Link>
        ))}
      </div>

      {/* ── Active Exams ── */}
      <div className="dashboard-section">
        <div className="section-header">
          <h2 className="section-heading"><ClipboardList size={18} /> Scheduled Examinations</h2>
          <Link to="/exams" className="section-link">All exams <ChevronRight size={14} /></Link>
        </div>
        {activeExams.length === 0 ? (
          <div className="section-empty"><ClipboardList size={32} /><p>No active examinations.</p></div>
        ) : (
          <div className="data-table-wrap">
            <table className="data-table">
              <thead><tr><th>Exam</th><th>Duration</th><th>Marks</th><th>Proctored</th><th>Status</th></tr></thead>
              <tbody>
                {activeExams.map(e => (
                  <tr key={e.id}>
                    <td style={{ fontWeight: 600 }}>{e.title}</td>
                    <td>{e.durationMinutes} min</td>
                    <td>{e.totalMarks}</td>
                    <td>{e.isProctored ? <span className="status-badge" style={{ background: 'rgba(124,58,237,0.12)', color: '#7C3AED' }}>AI Proctored</span> : '—'}</td>
                    <td><span className="status-badge success">Active</span></td>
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
