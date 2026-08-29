import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { getProgressOverview, getExams, getNotifications, getSubjects, getMyDoubts, getMyExamAttempts } from '../services/apiService'
import {
  BookOpen, ClipboardList, Bell, TrendingUp, Award, Flame, ChevronRight,
  CheckCircle2, Target, BarChart2, Sparkles, HelpCircle, Play, Star,
  GraduationCap, Users, Building2, Shield, School, LayoutDashboard,
  Activity, Clock, AlertTriangle, PlusCircle, Eye, FileText, MessageSquare
} from 'lucide-react'

function greetingFor(name) {
  const h = new Date().getHours()
  const time = h < 12 ? 'morning' : h < 17 ? 'afternoon' : 'evening'
  const first = (name || 'there').split(' ')[0]
  return { time, first }
}

/* ─────────────────────────────────────────────
   STUDENT DASHBOARD
───────────────────────────────────────────── */
function StudentDashboard({ user, userFullName }) {
  const [overview, setOverview] = useState(null)
  const [exams, setExams] = useState([])
  const [doubts, setDoubts] = useState([])
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getProgressOverview(user.id),
      getExams(),
      getNotifications(user.id),
      getMyDoubts(user.id),
    ])
      .then(([prog, examsRes, notifsRes, doubtsRes]) => {
        setOverview(prog.data)
        setExams(examsRes.data || [])
        setUnread((notifsRes.data || []).filter(n => !n.isRead).length)
        setDoubts(doubtsRes.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const { time, first } = greetingFor(userFullName)
  const completedExams = exams.filter(e => e.status === 'completed').length
  const activeExams = exams.filter(e => e.status === 'active').length

  return (
    <div className="page-container">
      {/* Hero */}
      <div className="dashboard-hero" style={{ background: 'linear-gradient(135deg, #4F46E5 0%, #7C3AED 50%, #0EA5E9 100%)' }}>
        <div className="dashboard-hero-content">
          <div className="dashboard-greeting">
            <GraduationCap size={16} />
            <span>Good {time}, student</span>
          </div>
          <h1 className="dashboard-hero-title">Welcome back, {first}! 🎓</h1>
          <p className="dashboard-hero-sub">
            {loading ? 'Loading your progress…'
              : overview
                ? `You've completed ${Math.round(overview.overallCompletionPercentage || overview.overallProgress || 0)}% of your courses. Keep pushing forward!`
                : 'Start learning and track your progress here.'}
          </p>
          {/* Streak pill */}
          {!loading && (overview?.studyStreakDays > 0) && (
            <div style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', background: 'rgba(255,255,255,0.18)', borderRadius: 'var(--radius-lg)', padding: '6px 14px', marginTop: '12px', fontSize: '13px', fontWeight: 600, color: '#fff' }}>
              <Flame size={14} /> {overview.studyStreakDays} day streak — don't break it!
            </div>
          )}
          <div style={{ display: 'flex', gap: '12px', marginTop: '18px', flexWrap: 'wrap' }}>
            <Link to="/subjects" className="btn-primary" style={{ background: 'rgba(255,255,255,0.22)', color: '#fff', border: '1px solid rgba(255,255,255,0.35)', backdropFilter: 'blur(8px)' }}>
              <BookOpen size={16} /> Continue Learning
            </Link>
            <Link to="/exams" className="btn-secondary" style={{ background: 'rgba(0,0,0,0.25)', color: '#fff', border: '1px solid rgba(255,255,255,0.2)' }}>
              <Play size={16} /> Take Exam
            </Link>
          </div>
        </div>
        <div className="dashboard-hero-art">
          <Award size={52} color="rgba(255,255,255,0.35)" />
        </div>
      </div>

      {/* Stats */}
      <div className="stats-grid">
        {[
          { label: 'Overall Progress', value: loading ? '…' : `${Math.round(overview?.overallCompletionPercentage || overview?.overallProgress || 0)}%`, icon: TrendingUp, color: '#4F46E5', sub: 'Course completion' },
          { label: 'Study Streak', value: loading ? '…' : (overview?.studyStreakDays ?? 0), icon: Flame, color: '#F59E0B', sub: 'Consecutive days' },
          { label: 'Active Exams', value: loading ? '…' : activeExams, icon: ClipboardList, color: '#0EA5E9', sub: 'Ready to attempt' },
          { label: 'Doubts Asked', value: loading ? '…' : doubts.length, icon: HelpCircle, color: '#14B8A6', sub: `${doubts.filter(d => d.status === 'answered').length} answered` },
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

      {/* Subject Progress Bars */}
      {overview?.subjectProgress?.length > 0 && (
        <div className="dashboard-section">
          <div className="section-header">
            <h2 className="section-heading"><BarChart2 size={18} /> My Subject Progress</h2>
            <Link to="/subjects" className="section-link">All subjects <ChevronRight size={14} /></Link>
          </div>
          <div className="progress-list">
            {overview.subjectProgress.map((s, i) => {
              const names = ['Mathematics', 'Science', 'English', 'Computer Science']
              const colors = ['#4F46E5', '#16A34A', '#F59E0B', '#0EA5E9']
              const pct = Math.round(s.completionPercentage || 0)
              return (
                <div key={s.subjectId} className="progress-item">
                  <div className="progress-item-header">
                    <span className="progress-subject-name">{names[i % names.length]}</span>
                    <span className="progress-pct" style={{ color: colors[i % colors.length] }}>{pct}%</span>
                  </div>
                  <div className="progress-track">
                    <div className="progress-fill" style={{ width: `${pct}%`, background: colors[i % colors.length] }} />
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
      )}

      {/* Quick Actions */}
      <div className="dashboard-section">
        <h2 className="section-heading"><Target size={18} /> Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/subjects',      icon: BookOpen,      label: 'Browse Subjects',   color: '#4F46E5' },
            { to: '/exams',         icon: ClipboardList, label: 'Take an Exam',      color: '#16A34A' },
            { to: '/assistant',     icon: Sparkles,      label: 'AI Assistant',      color: '#0EA5E9' },
            { to: '/doubts',        icon: HelpCircle,    label: 'Ask a Doubt',       color: '#14B8A6' },
            { to: '/notifications', icon: Bell,          label: `Notifications${unread > 0 ? ` (${unread})` : ''}`, color: '#DC2626' },
          ].map(({ to, icon: Icon, label, color }) => (
            <Link key={to} to={to} className="quick-action-card">
              <div className="qa-icon" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={20} /></div>
              <span className="qa-label">{label}</span>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}

/* ─────────────────────────────────────────────
   TEACHER DASHBOARD
───────────────────────────────────────────── */
function TeacherDashboard({ user, userFullName }) {
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [doubts, setDoubts] = useState([])
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getSubjects(),
      getExams(),
      getNotifications(user.id),
    ])
      .then(([subjectsRes, examsRes, notifsRes]) => {
        const mySubjects = (subjectsRes.data || []).filter(s => s.teacherId === user.id)
        setSubjects(mySubjects)
        setExams((examsRes.data || []).filter(e => e.createdBy === user.id))
        setUnread((notifsRes.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const { time, first } = greetingFor(userFullName)
  const activeExams = exams.filter(e => e.status === 'active').length

  return (
    <div className="page-container">
      {/* Hero */}
      <div className="dashboard-hero" style={{ background: 'linear-gradient(135deg, #0F766E 0%, #0891B2 50%, #1D4ED8 100%)' }}>
        <div className="dashboard-hero-content">
          <div className="dashboard-greeting">
            <FileText size={16} />
            <span>Good {time}, teacher</span>
          </div>
          <h1 className="dashboard-hero-title">Hello, {first}! 👩‍🏫</h1>
          <p className="dashboard-hero-sub">
            {loading ? 'Loading your dashboard…'
              : `You manage ${subjects.length} subject${subjects.length !== 1 ? 's' : ''} and have ${activeExams} active exam${activeExams !== 1 ? 's' : ''} running.`}
          </p>
          <div style={{ display: 'flex', gap: '12px', marginTop: '18px', flexWrap: 'wrap' }}>
            <Link to="/exams" className="btn-primary" style={{ background: 'rgba(255,255,255,0.22)', color: '#fff', border: '1px solid rgba(255,255,255,0.35)', backdropFilter: 'blur(8px)' }}>
              <ClipboardList size={16} /> Manage Exams
            </Link>
            <Link to="/doubts" className="btn-secondary" style={{ background: 'rgba(0,0,0,0.25)', color: '#fff', border: '1px solid rgba(255,255,255,0.2)' }}>
              <MessageSquare size={16} /> Student Doubts
            </Link>
          </div>
        </div>
        <div className="dashboard-hero-art">
          <FileText size={52} color="rgba(255,255,255,0.35)" />
        </div>
      </div>

      {/* Stats */}
      <div className="stats-grid">
        {[
          { label: 'My Subjects', value: loading ? '…' : subjects.length, icon: BookOpen, color: '#0F766E', sub: 'Courses taught' },
          { label: 'My Exams', value: loading ? '…' : exams.length, icon: ClipboardList, color: '#0891B2', sub: `${activeExams} currently active` },
          { label: 'Active Exams', value: loading ? '…' : activeExams, icon: Activity, color: '#1D4ED8', sub: 'In-progress assessments' },
          { label: 'Notifications', value: loading ? '…' : unread, icon: Bell, color: '#7C3AED', sub: 'Unread messages' },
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

      {/* My Subjects Cards */}
      {subjects.length > 0 && (
        <div className="dashboard-section">
          <div className="section-header">
            <h2 className="section-heading"><BookOpen size={18} /> My Assigned Subjects</h2>
            <Link to="/subjects" className="section-link">View all <ChevronRight size={14} /></Link>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))', gap: '16px' }}>
            {subjects.map(s => (
              <Link key={s.id} to={`/subjects/${s.id}`} className="card" style={{ textDecoration: 'none', display: 'block' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '8px' }}>
                  <div style={{ width: '36px', height: '36px', borderRadius: 'var(--radius-sm)', background: 'var(--primary-subtle)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                    <BookOpen size={18} color="var(--primary)" />
                  </div>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '14px', color: 'var(--text-main)' }}>{s.name}</div>
                    <div style={{ fontSize: '11px', color: 'var(--text-subtle)' }}>Class #{s.classId}</div>
                  </div>
                </div>
                <p style={{ fontSize: '12px', color: 'var(--text-muted)', lineHeight: 1.4, marginBottom: 0 }}>{s.description?.substring(0, 80)}…</p>
              </Link>
            ))}
          </div>
        </div>
      )}

      {/* Teacher Quick Actions */}
      <div className="dashboard-section">
        <h2 className="section-heading"><Target size={18} /> Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/subjects',      icon: BookOpen,      label: 'My Subjects',        color: '#0F766E' },
            { to: '/exams',         icon: ClipboardList, label: 'Manage Exams',       color: '#0891B2' },
            { to: '/doubts',        icon: HelpCircle,    label: 'Answer Doubts',      color: '#7C3AED' },
            { to: '/assistant',     icon: Sparkles,      label: 'AI Assistant',       color: '#0EA5E9' },
            { to: '/notifications', icon: Bell,          label: `Notifications${unread > 0 ? ` (${unread})` : ''}`, color: '#DC2626' },
          ].map(({ to, icon: Icon, label, color }) => (
            <Link key={to} to={to} className="quick-action-card">
              <div className="qa-icon" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={20} /></div>
              <span className="qa-label">{label}</span>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}

/* ─────────────────────────────────────────────
   SCHOOL ADMIN DASHBOARD
───────────────────────────────────────────── */
function SchoolAdminDashboard({ user, userFullName }) {
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getSubjects(),
      getExams(),
      getNotifications(user.id),
    ])
      .then(([subjectsRes, examsRes, notifsRes]) => {
        setSubjects(subjectsRes.data || [])
        setExams(examsRes.data || [])
        setUnread((notifsRes.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const { time, first } = greetingFor(userFullName)

  return (
    <div className="page-container">
      {/* Hero */}
      <div className="dashboard-hero" style={{ background: 'linear-gradient(135deg, #92400E 0%, #B45309 40%, #D97706 100%)' }}>
        <div className="dashboard-hero-content">
          <div className="dashboard-greeting">
            <Building2 size={16} />
            <span>Good {time}, School Admin</span>
          </div>
          <h1 className="dashboard-hero-title">Welcome, {first}! 🏫</h1>
          <p className="dashboard-hero-sub">
            {loading ? 'Loading school overview…'
              : `Your institution has ${subjects.length} subjects and ${exams.length} scheduled examinations.`}
          </p>
          <div style={{ display: 'flex', gap: '12px', marginTop: '18px', flexWrap: 'wrap' }}>
            <Link to="/school-admin" className="btn-primary" style={{ background: 'rgba(255,255,255,0.22)', color: '#fff', border: '1px solid rgba(255,255,255,0.35)', backdropFilter: 'blur(8px)' }}>
              <School size={16} /> Manage Institution
            </Link>
            <Link to="/subjects" className="btn-secondary" style={{ background: 'rgba(0,0,0,0.25)', color: '#fff', border: '1px solid rgba(255,255,255,0.2)' }}>
              <BookOpen size={16} /> View Curriculum
            </Link>
          </div>
        </div>
        <div className="dashboard-hero-art">
          <Building2 size={52} color="rgba(255,255,255,0.35)" />
        </div>
      </div>

      {/* Stats */}
      <div className="stats-grid">
        {[
          { label: 'Total Subjects', value: loading ? '…' : subjects.length, icon: BookOpen, color: '#92400E', sub: 'Across all classes' },
          { label: 'Total Exams', value: loading ? '…' : exams.length, icon: ClipboardList, color: '#B45309', sub: `${exams.filter(e => e.status === 'active').length} active now` },
          { label: 'Active Exams', value: loading ? '…' : exams.filter(e => e.status === 'active').length, icon: Activity, color: '#D97706', sub: 'Ongoing assessments' },
          { label: 'Notifications', value: loading ? '…' : unread, icon: Bell, color: '#7C3AED', sub: 'Unread alerts' },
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

      {/* Admin management panels */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '20px', marginBottom: '24px' }}>
        {/* Institution management */}
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '16px' }}>
            <div style={{ width: '38px', height: '38px', borderRadius: 'var(--radius-sm)', background: 'rgba(146,64,14,0.1)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <Building2 size={20} color="#92400E" />
            </div>
            <h3 style={{ fontWeight: 700, fontSize: '16px', color: 'var(--text-main)', margin: 0 }}>Institution Management</h3>
          </div>
          <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '16px', lineHeight: 1.5 }}>
            Manage school registrations, classes, teacher assignments, and student enrollments.
          </p>
          <Link to="/school-admin" className="btn-primary" style={{ width: '100%', justifyContent: 'center', display: 'flex' }}>
            <Eye size={15} /> Open Admin Panel
          </Link>
        </div>

        {/* Curriculum Management */}
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '16px' }}>
            <div style={{ width: '38px', height: '38px', borderRadius: 'var(--radius-sm)', background: 'rgba(180,83,9,0.1)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <BookOpen size={20} color="#B45309" />
            </div>
            <h3 style={{ fontWeight: 700, fontSize: '16px', color: 'var(--text-main)', margin: 0 }}>Curriculum Overview</h3>
          </div>
          <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '16px', lineHeight: 1.5 }}>
            Review all subjects, topics, and learning modules across every class in your school.
          </p>
          <Link to="/subjects" className="btn-secondary" style={{ width: '100%', justifyContent: 'center', display: 'flex' }}>
            <ChevronRight size={15} /> View Subjects
          </Link>
        </div>
      </div>

      {/* Quick Actions */}
      <div className="dashboard-section">
        <h2 className="section-heading"><Target size={18} /> Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/school-admin',  icon: Building2,     label: 'School Admin',       color: '#92400E' },
            { to: '/subjects',      icon: BookOpen,      label: 'Curriculum',         color: '#B45309' },
            { to: '/exams',         icon: ClipboardList, label: 'Examinations',       color: '#D97706' },
            { to: '/doubts',        icon: HelpCircle,    label: 'Doubt Hub',          color: '#0EA5E9' },
            { to: '/notifications', icon: Bell,          label: `Notifications${unread > 0 ? ` (${unread})` : ''}`, color: '#DC2626' },
          ].map(({ to, icon: Icon, label, color }) => (
            <Link key={to} to={to} className="quick-action-card">
              <div className="qa-icon" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={20} /></div>
              <span className="qa-label">{label}</span>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}

/* ─────────────────────────────────────────────
   PLATFORM ADMIN DASHBOARD
───────────────────────────────────────────── */
function PlatformAdminDashboard({ user, userFullName }) {
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getSubjects(),
      getExams(),
      getNotifications(user.id),
    ])
      .then(([subjectsRes, examsRes, notifsRes]) => {
        setSubjects(subjectsRes.data || [])
        setExams(examsRes.data || [])
        setUnread((notifsRes.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const { time, first } = greetingFor(userFullName)
  const proctoredExams = exams.filter(e => e.isProctored)
  const activeExams = exams.filter(e => e.status === 'active')

  return (
    <div className="page-container">
      {/* Hero */}
      <div className="dashboard-hero" style={{ background: 'linear-gradient(135deg, #1E1B4B 0%, #312E81 50%, #4338CA 100%)' }}>
        <div className="dashboard-hero-content">
          <div className="dashboard-greeting">
            <Shield size={16} />
            <span>Platform Administration</span>
          </div>
          <h1 className="dashboard-hero-title">Platform Overview, {first} 🛡️</h1>
          <p className="dashboard-hero-sub">
            {loading ? 'Loading platform metrics…'
              : `Skillnex is running with ${subjects.length} subjects, ${exams.length} exams (${activeExams.length} active), and ${proctoredExams.length} AI-proctored sessions.`}
          </p>
          <div style={{ display: 'flex', gap: '12px', marginTop: '18px', flexWrap: 'wrap' }}>
            <Link to="/school-admin" className="btn-primary" style={{ background: 'rgba(255,255,255,0.18)', color: '#fff', border: '1px solid rgba(255,255,255,0.35)', backdropFilter: 'blur(8px)' }}>
              <Building2 size={16} /> Manage Schools
            </Link>
            <Link to="/exams" className="btn-secondary" style={{ background: 'rgba(0,0,0,0.25)', color: '#fff', border: '1px solid rgba(255,255,255,0.2)' }}>
              <ClipboardList size={16} /> All Exams
            </Link>
          </div>
        </div>
        <div className="dashboard-hero-art">
          <Shield size={52} color="rgba(255,255,255,0.3)" />
        </div>
      </div>

      {/* Platform Stats */}
      <div className="stats-grid">
        {[
          { label: 'Total Subjects', value: loading ? '…' : subjects.length, icon: BookOpen, color: '#4338CA', sub: 'Platform-wide' },
          { label: 'Total Exams', value: loading ? '…' : exams.length, icon: ClipboardList, color: '#0891B2', sub: 'All institutions' },
          { label: 'AI-Proctored', value: loading ? '…' : proctoredExams.length, icon: Shield, color: '#16A34A', sub: 'Proctored exams' },
          { label: 'Active Now', value: loading ? '…' : activeExams.length, icon: Activity, color: '#DC2626', sub: 'Live assessments' },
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

      {/* Platform controls */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(270px, 1fr))', gap: '20px', marginBottom: '24px' }}>
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '14px' }}>
            <div style={{ width: '38px', height: '38px', borderRadius: 'var(--radius-sm)', background: 'rgba(67,56,202,0.1)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <Building2 size={20} color="#4338CA" />
            </div>
            <h3 style={{ fontWeight: 700, fontSize: '15px', color: 'var(--text-main)', margin: 0 }}>School Management</h3>
          </div>
          <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '14px', lineHeight: 1.5 }}>Register new schools, manage class structures, and oversee institutional data.</p>
          <Link to="/school-admin" className="btn-primary" style={{ display: 'flex', justifyContent: 'center', width: '100%' }}><Eye size={14} /> Open Panel</Link>
        </div>

        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '14px' }}>
            <div style={{ width: '38px', height: '38px', borderRadius: 'var(--radius-sm)', background: 'rgba(8,145,178,0.1)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <Shield size={20} color="#0891B2" />
            </div>
            <h3 style={{ fontWeight: 700, fontSize: '15px', color: 'var(--text-main)', margin: 0 }}>AI Proctoring Status</h3>
          </div>
          <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '14px', lineHeight: 1.5 }}>
            <span style={{ fontWeight: 700, color: '#16A34A' }}>{proctoredExams.length}</span> of {exams.length} exams are AI-proctored. Real-time monitoring is active.
          </p>
          <Link to="/exams" className="btn-secondary" style={{ display: 'flex', justifyContent: 'center', width: '100%' }}><ChevronRight size={14} /> View Exams</Link>
        </div>

        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '14px' }}>
            <div style={{ width: '38px', height: '38px', borderRadius: 'var(--radius-sm)', background: 'rgba(22,163,74,0.1)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <LayoutDashboard size={20} color="#16A34A" />
            </div>
            <h3 style={{ fontWeight: 700, fontSize: '15px', color: 'var(--text-main)', margin: 0 }}>Content & Curriculum</h3>
          </div>
          <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '14px', lineHeight: 1.5 }}>{subjects.length} subjects available across schools. Manage topics and AI-generated notes.</p>
          <Link to="/subjects" className="btn-secondary" style={{ display: 'flex', justifyContent: 'center', width: '100%' }}><ChevronRight size={14} /> Manage Subjects</Link>
        </div>
      </div>

      {/* Quick Actions */}
      <div className="dashboard-section">
        <h2 className="section-heading"><Target size={18} /> Platform Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/school-admin',  icon: Building2,     label: 'School Admin Panel', color: '#4338CA' },
            { to: '/subjects',      icon: BookOpen,      label: 'All Subjects',       color: '#0891B2' },
            { to: '/exams',         icon: ClipboardList, label: 'All Exams',          color: '#16A34A' },
            { to: '/doubts',        icon: HelpCircle,    label: 'Doubt Hub',          color: '#14B8A6' },
            { to: '/notifications', icon: Bell,          label: `Notifications${unread > 0 ? ` (${unread})` : ''}`, color: '#DC2626' },
          ].map(({ to, icon: Icon, label, color }) => (
            <Link key={to} to={to} className="quick-action-card">
              <div className="qa-icon" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={20} /></div>
              <span className="qa-label">{label}</span>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}

/* ─────────────────────────────────────────────
   ROOT ROUTER — picks the right dashboard
───────────────────────────────────────────── */
export default function DashboardPage() {
  const { user, userFullName, userRole } = useAuth()

  if (userRole === 'platform_admin') {
    return <PlatformAdminDashboard user={user} userFullName={userFullName} />
  }
  if (userRole === 'school_admin') {
    return <SchoolAdminDashboard user={user} userFullName={userFullName} />
  }
  if (userRole === 'teacher') {
    return <TeacherDashboard user={user} userFullName={userFullName} />
  }
  // student_school, student_self, or unknown → student dashboard
  return <StudentDashboard user={user} userFullName={userFullName} />
}
