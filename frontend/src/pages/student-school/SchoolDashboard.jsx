import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSubjects, getExams, getNotifications, getProgressOverview, getMyDoubts } from '../../services/apiService'
import {
  School, ClipboardList, Brain, TrendingUp, Bell, ChevronRight,
  BookOpen, HelpCircle, Award, Clock, CheckCircle2, AlertCircle,
  Calendar, Users, Sparkles, ArrowRight, Star
} from 'lucide-react'

function greeting() {
  const h = new Date().getHours()
  return h < 12 ? 'morning' : h < 17 ? 'afternoon' : 'evening'
}

const SUBJECT_COLORS = ['#0891B2', '#0F766E', '#7C3AED', '#059669']
const SUBJECT_NAMES  = ['Mathematics', 'Science', 'English', 'Computer Science']

export default function SchoolDashboard() {
  const { user, userFullName } = useAuth()
  const [subjects, setSubjects]   = useState([])
  const [exams, setExams]         = useState([])
  const [doubts, setDoubts]       = useState([])
  const [overview, setOverview]   = useState(null)
  const [unread, setUnread]       = useState(0)
  const [loading, setLoading]     = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getSubjects(), getExams(),
      getNotifications(user.id), getProgressOverview(user.id),
      getMyDoubts(user.id),
    ])
      .then(([subR, exR, notR, ovR, dbtR]) => {
        setSubjects(subR.data || [])
        setExams(exR.data || [])
        setUnread((notR.data || []).filter(n => !n.isRead).length)
        setOverview(ovR.data)
        setDoubts(dbtR.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const first = (userFullName || 'Student').split(' ')[0]
  const pct   = Math.round(overview?.overallCompletionPercentage || overview?.overallProgress || 0)
  const activeExams    = exams.filter(e => e.status === 'active')
  const openDoubts     = doubts.filter(d => d.status !== 'answered')
  const answeredDoubts = doubts.filter(d => d.status === 'answered')

  return (
    <div className="page-container">

      {/* ── School Student Hero ── */}
      <div className="role-hero hero-school-student">
        <div className="role-hero-content">
          <div className="role-hero-eyebrow">
            <School size={14} /> Good {greeting()}, {first}!
          </div>
          <h1 className="role-hero-title">Welcome to your<br />school portal 🏫</h1>
          <p className="role-hero-sub">
            {loading ? 'Loading your class data…'
              : `You've completed ${pct}% of your curriculum. ${activeExams.length} exam${activeExams.length !== 1 ? 's' : ''} available.`}
          </p>
          <div className="role-hero-actions">
            <Link to="/subjects" className="hero-btn-primary"><BookOpen size={15} /> View Curriculum</Link>
            <Link to="/doubts" className="hero-btn-ghost"><Brain size={15} /> Ask AI</Link>
          </div>
        </div>
        <div className="hero-school-badge">
          <School size={60} color="rgba(255,255,255,0.25)" />
        </div>
      </div>

      {/* ── KPI Stats ── */}
      <div className="stats-grid">
        {[
          { label: 'Overall Progress', value: loading ? '…' : `${pct}%`,          icon: TrendingUp,   color: '#0891B2' },
          { label: 'Active Exams',     value: loading ? '…' : activeExams.length,  icon: ClipboardList, color: '#0F766E' },
          { label: 'Subjects',         value: loading ? '…' : subjects.length,      icon: BookOpen,     color: '#7C3AED' },
          { label: 'Answers Received', value: loading ? '…' : answeredDoubts.length, icon: CheckCircle2, color: '#D97706' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={22} /></div>
            <div className="stat-body">
              <div className="stat-value">{value}</div>
              <div className="stat-label">{label}</div>
            </div>
          </div>
        ))}
      </div>

      {/* ── Two column ── */}
      <div className="dashboard-two-col">
        {/* My Subjects */}
        <div className="dashboard-section" style={{ flex: 1.5 }}>
          <div className="section-header">
            <h2 className="section-heading"><BookOpen size={18} /> My Subjects</h2>
            <Link to="/subjects" className="section-link">All <ChevronRight size={14} /></Link>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(180px, 1fr))', gap: '12px' }}>
            {loading ? <div className="spinner-sm" /> : subjects.slice(0, 4).map((s, i) => {
              const prog = overview?.subjectProgress?.find(p => p.subjectId === s.id)
              const pct2 = Math.round(prog?.completionPercentage || [75, 60, 45, 80][i] || 50)
              return (
                <Link key={s.id} to={`/subjects/${s.id}`} className="subject-card-compact" style={{ '--subject-accent': SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}>
                  <div className="subject-card-name">{s.name || SUBJECT_NAMES[i]}</div>
                  <div className="subject-card-progress-track">
                    <div className="subject-card-progress-fill" style={{ width: `${pct2}%`, background: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }} />
                  </div>
                  <div className="subject-card-pct" style={{ color: SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}>{pct2}%</div>
                </Link>
              )
            })}
          </div>
        </div>

        {/* Upcoming Exams */}
        <div className="dashboard-section" style={{ flex: 1 }}>
          <div className="section-header">
            <h2 className="section-heading"><Calendar size={18} /> Upcoming Exams</h2>
            <Link to="/exams" className="section-link">All <ChevronRight size={14} /></Link>
          </div>
          {activeExams.length === 0 ? (
            <div className="section-empty"><Clock size={28} /><p>No exams scheduled.</p></div>
          ) : (
            <div className="exam-list">
              {activeExams.slice(0, 3).map(exam => (
                <div key={exam.id} className="exam-list-item">
                  <div className="exam-list-icon" style={{ color: '#0891B2' }}><ClipboardList size={16} /></div>
                  <div className="exam-list-body">
                    <div className="exam-list-title">{exam.title}</div>
                    <div className="exam-list-meta">{exam.durationMinutes} min
                      {exam.isProctored && <span className="proctored-tag">Proctored</span>}
                    </div>
                  </div>
                  <Link to="/exams" className="exam-list-cta">Take <ArrowRight size={13} /></Link>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* ── Teacher Answers & Quick Actions ── */}
      <div className="dashboard-two-col">
        {/* Teacher Doubt Answers */}
        <div className="dashboard-section" style={{ flex: 1 }}>
          <div className="section-header">
            <h2 className="section-heading"><HelpCircle size={18} /> Teacher Answers</h2>
            <Link to="/doubts" className="section-link">All doubts <ChevronRight size={14} /></Link>
          </div>
          {answeredDoubts.length === 0 ? (
            <div className="section-empty"><HelpCircle size={28} /><p>No answers yet.</p><Link to="/doubts" className="btn-primary-sm" style={{ marginTop: '10px' }}>Ask a doubt</Link></div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {answeredDoubts.slice(0, 3).map(d => (
                <div key={d.id} className="doubt-list-item">
                  <div className="doubt-status-dot" style={{ background: 'var(--success)' }} />
                  <div className="doubt-list-body">
                    <div className="doubt-list-q">{d.question?.substring(0, 70)}…</div>
                    <div className="doubt-list-meta" style={{ color: 'var(--success)' }}>✓ Teacher answered</div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Quick Actions */}
        <div className="dashboard-section" style={{ flex: 1 }}>
          <h2 className="section-heading" style={{ marginBottom: '16px' }}>Quick Actions</h2>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {[
              { to: '/doubts',   icon: Brain,        label: 'Ask AI a Question', color: '#0891B2', desc: 'Get instant AI answers' },
              { to: '/exams',    icon: ClipboardList, label: 'Take an Exam',     color: '#0F766E', desc: 'Proctored assessments' },
              { to: '/subjects', icon: BookOpen,     label: 'Study a Topic',    color: '#7C3AED', desc: 'AI notes & quizzes' },
            ].map(({ to, icon: Icon, label, desc, color }) => (
              <Link key={to} to={to} className="quick-action-row">
                <div className="qa-row-icon" style={{ background: `${color}18`, color }}><Icon size={18} /></div>
                <div><div className="qa-row-label">{label}</div><div className="qa-row-desc">{desc}</div></div>
                <ChevronRight size={14} color="var(--text-subtle)" />
              </Link>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
