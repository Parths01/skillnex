import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { getProgressOverview, getExams, getNotifications } from '../services/apiService'
import {
  LayoutDashboard, BookOpen, ClipboardList, Bell,
  TrendingUp, Award, Flame, ChevronRight, Clock,
  CheckCircle2, Target, BarChart2, Sparkles
} from 'lucide-react'

export default function DashboardPage() {
  const { user, userFullName, userRole } = useAuth()
  const [overview, setOverview] = useState(null)
  const [exams, setExams] = useState([])
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getProgressOverview(user.id),
      getExams(),
      getNotifications(user.id),
    ])
      .then(([prog, examsRes, notifsRes]) => {
        setOverview(prog.data)
        setExams(examsRes.data || [])
        setUnread((notifsRes.data || []).filter(n => !n.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const greeting = () => {
    const h = new Date().getHours()
    if (h < 12) return 'Good morning'
    if (h < 17) return 'Good afternoon'
    return 'Good evening'
  }

  const stats = [
    {
      label: 'Subjects Enrolled',
      value: overview?.subjectsEnrolled ?? '–',
      icon: BookOpen,
      color: '#4F46E5',
      sub: 'Active learning tracks',
    },
    {
      label: 'Overall Progress',
      value: overview ? `${Math.round(overview.overallProgress || 0)}%` : '–',
      icon: TrendingUp,
      color: '#16A34A',
      sub: 'Topics completed',
    },
    {
      label: 'Study Streak',
      value: overview?.studyStreakDays ?? '0',
      icon: Flame,
      color: '#D97706',
      sub: 'consecutive days',
    },
    {
      label: 'Upcoming Exams',
      value: exams.filter(e => e.status === 'active').length,
      icon: ClipboardList,
      color: '#0EA5E9',
      sub: 'Ready to take',
    },
  ]

  return (
    <div className="page-container">
      {/* Welcome banner */}
      <div className="dashboard-hero">
        <div className="dashboard-hero-content">
          <div className="dashboard-greeting">
            <Sparkles size={16} />
            <span>{greeting()}</span>
          </div>
          <h1 className="dashboard-hero-title">Welcome back, {(userFullName || 'Student').split(' ')[0]}!</h1>
          <p className="dashboard-hero-sub">
            {loading ? 'Loading your progress…' :
              overview ? `You've completed ${overview.overallCompletionPercentage?.toFixed(0) || 0}% of your courses. Keep it up!`
                : 'Start learning and track your progress here.'}
          </p>
          <div style={{ display: 'flex', gap: '12px', marginTop: '18px', flexWrap: 'wrap' }}>
            <Link to="/subjects" className="btn-primary">
              <BookOpen size={16} /> Continue Learning
            </Link>
            <Link to="/exams" className="btn-secondary">
              <ClipboardList size={16} /> View Exams
            </Link>
          </div>
        </div>
        <div className="dashboard-hero-art">
          <Award size={48} color="var(--primary)" />
        </div>
      </div>

      {/* Stats row */}
      <div className="stats-grid">
        {stats.map(({ label, value, icon: Icon, color, sub }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}>
              <Icon size={22} />
            </div>
            <div className="stat-body">
              <div className="stat-value">{loading ? '…' : value}</div>
              <div className="stat-label">{label}</div>
              <div className="stat-sub">{sub}</div>
            </div>
          </div>
        ))}
      </div>

      {/* Subject progress bars */}
      {overview?.subjectProgress && overview.subjectProgress.length > 0 && (
        <div className="dashboard-section">
          <div className="section-header">
            <h2 className="section-heading"><BarChart2 size={18} /> Subject Progress</h2>
            <Link to="/subjects" className="section-link">View all <ChevronRight size={14} /></Link>
          </div>
          <div className="progress-list">
            {overview.subjectProgress.map(s => (
              <div key={s.subjectId} className="progress-item">
                <div className="progress-item-header">
                  <span className="progress-subject-name">Subject #{s.subjectId}</span>
                  <span className="progress-pct">{s.completionPercentage?.toFixed(0)}%</span>
                </div>
                <div className="progress-track">
                  <div
                    className="progress-fill"
                    style={{ width: `${s.completionPercentage || 0}%` }}
                  />
                </div>
                <div className="progress-meta">
                  <CheckCircle2 size={12} color="var(--success)" />
                  <span>{s.topicsCompleted}/{s.totalTopics} topics</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Quick actions */}
      <div className="dashboard-section">
        <h2 className="section-heading"><Target size={18} /> Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/subjects',       icon: BookOpen,      label: 'Browse Subjects',   color: '#4F46E5' },
            { to: '/exams',          icon: ClipboardList, label: 'Take an Exam',      color: '#16A34A' },
            { to: '/assistant',      icon: Sparkles,      label: 'AI Assistant',      color: '#0EA5E9' },
            { to: '/doubts',         icon: Clock,         label: 'Ask a Doubt',       color: '#14B8A6' },
            { to: '/notifications',  icon: Bell,          label: `Notifications${unread > 0 ? ` (${unread})` : ''}`, color: '#DC2626' },
          ].map(({ to, icon: Icon, label, color }) => (
            <Link key={to} to={to} className="quick-action-card">
              <div className="qa-icon" style={{ backgroundColor: 'var(--bg-section)', color }}>
                <Icon size={20} />
              </div>
              <span className="qa-label">{label}</span>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}
