import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSubjects, getExams, getNotifications } from '../../services/apiService'
import {
  Users, ClipboardList, HelpCircle, BookOpen, BarChart2,
  ChevronRight, TrendingUp, PenSquare, Brain, Play,
  CheckCircle2, Clock, AlertCircle, ArrowRight, Sparkles, GraduationCap
} from 'lucide-react'

function greeting() {
  const h = new Date().getHours()
  return h < 12 ? 'morning' : h < 17 ? 'afternoon' : 'evening'
}

export default function TeacherDashboard() {
  const { user, userFullName } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [exams, setExams]       = useState([])
  const [unread, setUnread]     = useState(0)
  const [loading, setLoading]   = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([getSubjects(), getExams(), getNotifications(user.id)])
      .then(([subR, exR, notR]) => {
        setSubjects((subR.data || []).filter(s => s.teacherId === user.id))
        setExams((exR.data || []).filter(e => e.createdBy === user.id))
        setUnread((notR.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const first = (userFullName || 'Teacher').split(' ')[0]
  const activeExams   = exams.filter(e => e.status === 'active')
  const proctoredExams = exams.filter(e => e.isProctored)

  return (
    <div className="page-container">

      {/* ── Teacher Hero ── */}
      <div className="role-hero hero-teacher">
        <div className="role-hero-content">
          <div className="role-hero-eyebrow">
            <GraduationCap size={14} /> Good {greeting()}, {first}!
          </div>
          <h1 className="role-hero-title">Your teaching<br />command center 👩‍🏫</h1>
          <p className="role-hero-sub">
            {loading ? 'Loading your classes…'
              : `You manage ${subjects.length} subject${subjects.length !== 1 ? 's' : ''} and have ${activeExams.length} active exam${activeExams.length !== 1 ? 's' : ''} running.`}
          </p>
          <div className="role-hero-actions">
            <Link to="/exams" className="hero-btn-primary"><ClipboardList size={15} /> Manage Exams</Link>
            <Link to="/doubts" className="hero-btn-ghost"><HelpCircle size={15} /> View Doubts</Link>
          </div>
        </div>
        <div className="hero-school-badge">
          <GraduationCap size={60} color="rgba(255,255,255,0.25)" />
        </div>
      </div>

      {/* ── KPI Stats ── */}
      <div className="stats-grid">
        {[
          { label: 'My Subjects',    value: loading ? '…' : subjects.length,       icon: BookOpen,    color: '#059669', sub: 'Assigned courses' },
          { label: 'My Exams',       value: loading ? '…' : exams.length,          icon: ClipboardList, color: '#0891B2', sub: `${activeExams.length} active` },
          { label: 'AI-Proctored',   value: loading ? '…' : proctoredExams.length, icon: CheckCircle2, color: '#7C3AED', sub: 'Proctored exams' },
          { label: 'Notifications',  value: loading ? '…' : unread,                icon: Sparkles,    color: '#D97706', sub: 'Unread' },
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

      {/* ── My Subjects + Active Exams ── */}
      <div className="dashboard-two-col">
        {/* Subjects */}
        <div className="dashboard-section" style={{ flex: 1.3 }}>
          <div className="section-header">
            <h2 className="section-heading"><BookOpen size={18} /> My Subjects</h2>
            <Link to="/subjects" className="section-link">All <ChevronRight size={14} /></Link>
          </div>
          {loading ? <div className="spinner-sm" /> : subjects.length === 0 ? (
            <div className="section-empty"><BookOpen size={32} /><p>No subjects assigned yet.</p></div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {subjects.slice(0, 4).map((s, i) => (
                <Link key={s.id} to={`/subjects/${s.id}`} className="subject-row-card">
                  <div className="subject-row-dot" style={{ background: ['#059669','#0891B2','#7C3AED','#D97706'][i % 4] }} />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 600, fontSize: '14px', color: 'var(--text-main)' }}>{s.name}</div>
                    <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>{s.description?.substring(0, 55)}…</div>
                  </div>
                  <ChevronRight size={14} color="var(--text-subtle)" />
                </Link>
              ))}
            </div>
          )}
        </div>

        {/* Active Exams */}
        <div className="dashboard-section" style={{ flex: 1 }}>
          <div className="section-header">
            <h2 className="section-heading"><Play size={18} /> Active Exams</h2>
            <Link to="/exams" className="section-link">All <ChevronRight size={14} /></Link>
          </div>
          {activeExams.length === 0 ? (
            <div className="section-empty">
              <Clock size={28} /><p>No active exams.</p>
              <Link to="/exams" className="btn-primary-sm" style={{ marginTop: '10px' }}>Create Exam</Link>
            </div>
          ) : (
            <div className="exam-list">
              {activeExams.slice(0, 3).map(exam => (
                <div key={exam.id} className="exam-list-item">
                  <div className="exam-list-icon" style={{ color: '#059669' }}><Play size={16} /></div>
                  <div className="exam-list-body">
                    <div className="exam-list-title">{exam.title}</div>
                    <div className="exam-list-meta">{exam.durationMinutes} min · {exam.totalMarks} marks</div>
                  </div>
                  <span className="status-badge success">Live</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* ── Quick Teaching Actions ── */}
      <div className="dashboard-section">
        <h2 className="section-heading" style={{ marginBottom: '16px' }}>Teaching Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/my-classes',    icon: Users,        label: 'My Classes',         color: '#059669', desc: 'Manage students & classes' },
            { to: '/exams',         icon: ClipboardList, label: 'Create / View Exams', color: '#0891B2', desc: 'Schedule proctored tests' },
            { to: '/question-bank', icon: PenSquare,    label: 'Question Bank',      color: '#7C3AED', desc: 'Create & organize questions' },
            { to: '/doubts',        icon: HelpCircle,   label: 'Answer Doubts',      color: '#D97706', desc: 'Help waiting students' },
            { to: '/analytics',     icon: BarChart2,    label: 'Analytics',          color: '#0F766E', desc: 'Student performance reports' },
            { to: '/assistant',     icon: Brain,        label: 'AI Workspace',       color: '#4F46E5', desc: 'Generate notes & questions' },
          ].map(({ to, icon: Icon, label, color, desc }) => (
            <Link key={to} to={to} className="quick-action-card-rich">
              <div className="qa-icon-rich" style={{ background: `${color}18`, color }}><Icon size={22} /></div>
              <div className="qa-body"><div className="qa-label">{label}</div><div className="qa-desc">{desc}</div></div>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}
