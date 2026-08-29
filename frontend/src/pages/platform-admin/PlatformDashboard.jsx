import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getSchools, getSubjects, getExams, getNotifications } from '../../services/apiService'
import { useAuth } from '../../context/AuthContext'
import {
  Shield, Building2, Users, ClipboardList, BarChart2, Activity,
  Zap, BookOpen, TrendingUp, AlertTriangle, CheckCircle2,
  ChevronRight, Server, Globe, Eye, ArrowRight
} from 'lucide-react'

export default function PlatformDashboard() {
  const { user, userFullName } = useAuth()
  const [schools, setSchools]   = useState([])
  const [subjects, setSubjects] = useState([])
  const [exams, setExams]       = useState([])
  const [unread, setUnread]     = useState(0)
  const [loading, setLoading]   = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([getSchools(), getSubjects(), getExams(), getNotifications(user.id)])
      .then(([schR, subR, exR, notR]) => {
        setSchools(schR.data || [])
        setSubjects(subR.data || [])
        setExams(exR.data || [])
        setUnread((notR.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const first = (userFullName || 'Admin').split(' ')[0]
  const activeExams    = exams.filter(e => e.status === 'active')
  const proctoredExams = exams.filter(e => e.isProctored)
  // Simulated platform-wide metrics
  const TOTAL_USERS = 21
  const AI_REQUESTS = 1247

  return (
    <div className="page-container">

      {/* ── Platform Admin Hero ── */}
      <div className="role-hero hero-platform">
        <div className="role-hero-content">
          <div className="role-hero-eyebrow">
            <Shield size={14} /> Platform Administration
          </div>
          <h1 className="role-hero-title">Platform Overview<br />{first} 🛡️</h1>
          <p className="role-hero-sub">
            {loading ? 'Loading platform metrics…'
              : `${schools.length} schools · ${TOTAL_USERS} users · ${exams.length} exams (${activeExams.length} active) · ${AI_REQUESTS.toLocaleString()} AI requests`}
          </p>
          <div className="role-hero-actions">
            <Link to="/all-schools" className="hero-btn-primary"><Building2 size={15} /> Manage Schools</Link>
            <Link to="/all-users" className="hero-btn-ghost"><Users size={15} /> All Users</Link>
          </div>
        </div>
        <div className="hero-school-badge">
          <Shield size={60} color="rgba(255,255,255,0.25)" />
        </div>
      </div>

      {/* ── Platform KPIs ── */}
      <div className="stats-grid">
        {[
          { label: 'Total Schools',  value: loading ? '…' : schools.length,  icon: Building2,   color: '#4338CA', sub: 'Registered institutions' },
          { label: 'Total Users',    value: loading ? '…' : TOTAL_USERS,     icon: Users,       color: '#0891B2', sub: 'All roles' },
          { label: 'Total Exams',    value: loading ? '…' : exams.length,    icon: ClipboardList, color: '#059669', sub: `${activeExams.length} active` },
          { label: 'AI Requests',    value: loading ? '…' : AI_REQUESTS.toLocaleString(), icon: Zap, color: '#7C3AED', sub: 'This month' },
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

      {/* ── Control Panels ── */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(260px, 1fr))', gap: '16px', marginBottom: '24px' }}>
        {[
          { to: '/all-schools', icon: Building2, title: 'School Management', desc: 'Register, view, and manage all institutions on the platform.', color: '#4338CA' },
          { to: '/all-users',   icon: Users,     title: 'User Management',   desc: 'View all students, teachers, and administrators across schools.', color: '#0891B2' },
          { to: '/exams',       icon: Shield,    title: 'AI Proctoring',     desc: `${proctoredExams.length} of ${exams.length} exams are AI-proctored with real-time monitoring.`, color: '#059669' },
          { to: '/audit-logs',  icon: Activity,  title: 'Audit Logs',        desc: 'Full platform activity log for security and compliance.', color: '#DC2626' },
          { to: '/assistant',   icon: Zap,       title: 'AI Usage',          desc: `${AI_REQUESTS.toLocaleString()} requests this month. Monitor token usage and AI health.`, color: '#7C3AED' },
          { to: '/subjects',    icon: BookOpen,  title: 'Curriculum',        desc: `${subjects.length} subjects available. Manage content across all schools.`, color: '#D97706' },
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

      {/* ── Schools List ── */}
      <div className="dashboard-section">
        <div className="section-header">
          <h2 className="section-heading"><Building2 size={18} /> Registered Schools</h2>
          <Link to="/all-schools" className="section-link">All schools <ChevronRight size={14} /></Link>
        </div>
        {schools.length === 0 ? (
          <div className="section-empty"><Building2 size={36} /><p>No schools registered yet.</p></div>
        ) : (
          <div className="data-table-wrap">
            <table className="data-table">
              <thead><tr><th>School</th><th>Email</th><th>Phone</th><th>Status</th></tr></thead>
              <tbody>
                {schools.map(s => (
                  <tr key={s.id}>
                    <td><strong>{s.name}</strong></td>
                    <td style={{ color: 'var(--text-muted)', fontSize: '13px' }}>{s.email}</td>
                    <td style={{ color: 'var(--text-muted)', fontSize: '13px' }}>{s.phone}</td>
                    <td><span className={`status-badge ${s.isActive ? 'success' : 'warning'}`}>{s.isActive ? 'Active' : 'Inactive'}</span></td>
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
