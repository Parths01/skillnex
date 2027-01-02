import { createElement, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import { getProgressOverview, getExams, getNotifications, getMyDoubts, getSubjects } from '../../services/apiService'
import {
  Brain, BookOpen, ClipboardList, HelpCircle,
  Sparkles, ChevronRight, CheckCircle2, Clock, BarChart2, Target,
  Play, ArrowRight
} from 'lucide-react'

const SUBJECT_COLORS = ['var(--studio-chart-1)', 'var(--studio-chart-2)', 'var(--studio-chart-3)', 'var(--studio-chart-4)', 'var(--studio-chart-5)']

export default function SelfDashboard() {
  const { user, userFullName } = useAuth()
  const [overview, setOverview]   = useState(null)
  const [exams, setExams]         = useState([])
  const [doubts, setDoubts]       = useState([])
  const [subjects, setSubjects]   = useState([])
  const [unread, setUnread]       = useState(0)
  const [loading, setLoading]     = useState(true)
  const [loadError, setLoadError] = useState(false)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      getProgressOverview(user.id),
      getExams(),
      getNotifications(user.id),
      getMyDoubts(user.id),
      getSubjects(),
    ])
      .then(([prog, exR, notR, dbtR, subR]) => {
        setOverview(prog.data)
        setExams(exR.data || [])
        setUnread((notR.data || []).filter(n => !n.isRead).length)
        setDoubts(dbtR.data || [])
        setSubjects(subR.data || [])
      })
      .catch(() => setLoadError(true))
      .finally(() => setLoading(false))
  }, [user])

  const first  = (userFullName || 'Learner').split(' ')[0]
  const pct    = Math.round(overview?.overallCompletionPercentage || overview?.overallProgress || 0)
  const topicsCompleted = overview?.topicsCompleted ?? null
  const totalTopics = overview?.totalTopics ?? null
  const activeExams  = exams.filter(e => e.status === 'active').length
  const openDoubts   = doubts.filter(d => d.status !== 'answered').length

  return (
    <div className="page-container studio-dashboard">
      <div className="studio-welcome">
        <h1>Make today count, {first}.</h1>
        <p>Here's what's next on your learning journey.</p>
      </div>

      {loadError && <div className="studio-dashboard-alert" role="alert">Some learning information could not be loaded. Refresh the page to try again.</div>}

      {/* ── Hero Banner ── */}
      <div className="role-hero hero-self">
        <div className="role-hero-content">
          <div className="role-hero-eyebrow">
            <Sparkles size={14} /> Continue learning
          </div>
          <h1 className="role-hero-title">One topic at a time.</h1>
          <p className="role-hero-sub">
            {loading ? 'Loading your progress…'
              : overview ? `You've completed ${pct}% of your recorded topics. Keep learning or practice an assessment.` : 'Explore your subjects and use AI tools to keep learning.'}
          </p>
          <div className="role-hero-actions">
            <Link to="/subjects" className="hero-btn-primary">
              <Play size={15} /> Continue Learning
            </Link>
            <Link to="/assistant" className="hero-btn-ghost">
              <Brain size={15} /> Ask AI
            </Link>
          </div>
        </div>
        {/* Progress Circle (CSS-based) */}
        <div className="hero-progress-ring">
          <svg width="110" height="110" viewBox="0 0 110 110">
            <circle cx="55" cy="55" r="45" fill="none" stroke="rgba(255,255,255,0.15)" strokeWidth="8" />
            <circle
              cx="55" cy="55" r="45" fill="none"
              stroke="rgba(255,255,255,0.85)" strokeWidth="8"
              strokeDasharray={`${2 * Math.PI * 45}`}
              strokeDashoffset={`${2 * Math.PI * 45 * (1 - (loading ? 0 : pct / 100))}`}
              strokeLinecap="round"
              transform="rotate(-90 55 55)"
              style={{ transition: 'stroke-dashoffset 1s ease' }}
            />
          </svg>
          <div className="ring-label">
            <div className="ring-value">{loading || !overview ? '—' : `${pct}%`}</div>
            <div className="ring-sub">Complete</div>
          </div>
        </div>
      </div>

      {/* ── Quick KPI Row ── */}
      <div className="stats-grid">
        {[
          { label: 'Topics completed', value: loading ? '…' : topicsCompleted ?? '—', icon: BookOpen, color: '#164D43', sub: totalTopics == null ? 'Progress unavailable' : `${totalTopics} tracked topics` },
          { label: 'Active Exams',    value: loading ? '…' : loadError ? '—' : activeExams,  icon: ClipboardList, color: '#4F46E5', sub: 'ready to take' },
          { label: 'Open Doubts',     value: loading ? '…' : loadError ? '—' : openDoubts,   icon: HelpCircle,   color: '#0EA5E9', sub: 'awaiting answers' },
          { label: 'Notifications',   value: loading ? '…' : loadError ? '—' : unread,       icon: Sparkles,     color: '#7C3AED', sub: 'unread' },
        ].map(item => (
          <div key={item.label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color: item.color }}>{createElement(item.icon, { size: 22 })}</div>
            <div className="stat-body">
              <div className="stat-value">{item.value}</div>
              <div className="stat-label">{item.label}</div>
              <div className="stat-sub">{item.sub}</div>
            </div>
          </div>
        ))}
      </div>

      {/* ── Subject Progress ── */}
      {(overview?.subjectProgress?.length > 0 || subjects.length > 0) && (
        <div className="dashboard-section">
          <div className="section-header">
            <h2 className="section-heading"><BarChart2 size={18} /> Subject Progress</h2>
            <Link to="/subjects" className="section-link">View all <ChevronRight size={14} /></Link>
          </div>
          <div className="progress-list">
            {(overview?.subjectProgress?.length > 0 ? overview.subjectProgress : subjects.slice(0, 4).map(s => ({
              subjectId: s.id, completionPercentage: null,
              topicsCompleted: null, totalTopics: null, name: s.name
            }))).map((s, i) => {
              const name  = s.name || subjects.find(subject => String(subject.id) === String(s.subjectId))?.name || 'Subject'
              const color = SUBJECT_COLORS[i % SUBJECT_COLORS.length]
              const pct2  = s.completionPercentage == null ? null : Math.max(0, Math.min(100, Math.round(s.completionPercentage)))
              return (
                <div key={s.subjectId || i} className="progress-item">
                  <div className="progress-item-header">
                    <span className="progress-subject-name" style={{ color }}>{name}</span>
                    <span className="progress-pct">{pct2 == null ? 'Not started' : `${pct2}%`}</span>
                  </div>
                  <div className="progress-track">
                    <div className="progress-fill" style={{ width: `${pct2 ?? 0}%`, background: color }} />
                  </div>
                  <div className="progress-meta">
                    <CheckCircle2 size={12} color="var(--success)" />
                    <span>{s.topicsCompleted == null || s.totalTopics == null ? 'No progress recorded' : `${s.topicsCompleted}/${s.totalTopics} topics`}</span>
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      )}

      {/* ── AI Recommendations + Upcoming Exams ── */}
      <div className="dashboard-two-col">
        {/* Upcoming Exams */}
        <div className="dashboard-section" style={{ flex: 1 }}>
          <div className="section-header">
            <h2 className="section-heading"><ClipboardList size={18} /> Upcoming Exams</h2>
            <Link to="/exams" className="section-link">All exams <ChevronRight size={14} /></Link>
          </div>
          {loading ? (
            <div className="section-loading"><div className="spinner-sm" /></div>
          ) : loadError ? (
            <div className="section-empty"><p>Exam information is unavailable.</p></div>
          ) : exams.filter(e => e.status === 'active').length === 0 ? (
            <div className="section-empty"><Clock size={32} /><p>No active exams right now.</p></div>
          ) : (
            <div className="exam-list">
              {exams.filter(e => e.status === 'active').slice(0, 3).map(exam => (
                <div key={exam.id} className="exam-list-item">
                  <div className="exam-list-icon"><ClipboardList size={16} /></div>
                  <div className="exam-list-body">
                    <div className="exam-list-title">{exam.title}</div>
                    <div className="exam-list-meta">{exam.durationMinutes} min · {exam.totalMarks} marks
                      {exam.isProctored && <span className="proctored-tag">AI Proctored</span>}
                    </div>
                  </div>
                  <Link to="/exams" className="exam-list-cta">Take <ArrowRight size={13} /></Link>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Doubts */}
        <div className="dashboard-section" style={{ flex: 1 }}>
          <div className="section-header">
            <h2 className="section-heading"><HelpCircle size={18} /> My Doubts</h2>
            <Link to="/doubts" className="section-link">View all <ChevronRight size={14} /></Link>
          </div>
          {loading ? (
            <div className="section-loading"><div className="spinner-sm" /></div>
          ) : loadError ? (
            <div className="section-empty"><p>Doubt information is unavailable.</p></div>
          ) : doubts.length === 0 ? (
            <div className="section-empty"><HelpCircle size={32} /><p>No doubts yet. Ask AI anything!</p>
              <Link to="/doubts" className="btn-primary-sm" style={{ marginTop: '10px' }}>Ask AI</Link>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {doubts.slice(0, 3).map(d => (
                <div key={d.id} className="doubt-list-item">
                  <div className="doubt-status-dot" style={{ background: d.status === 'answered' ? 'var(--success)' : 'var(--warning)' }} />
                  <div className="doubt-list-body">
                    <div className="doubt-list-q">{d.question?.substring(0, 70)}…</div>
                    <div className="doubt-list-meta">{d.subjectName || 'General'} · {d.status === 'answered' ? '✓ Answered' : 'Pending'}</div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* ── Quick Action Grid ── */}
      <div className="dashboard-section">
        <h2 className="section-heading"><Target size={18} /> Quick Actions</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/subjects',    icon: BookOpen,      label: 'Browse Subjects',   color: '#4F46E5', desc: 'Explore AI notes & topics' },
            { to: '/exams',       icon: ClipboardList, label: 'Take an Exam',      color: '#059669', desc: 'AI-proctored assessments' },
            { to: '/assistant',   icon: Brain,         label: 'AI Chat',           color: '#0EA5E9', desc: 'Chat with AI tutor' },
            { to: '/doubts',      icon: HelpCircle,    label: 'Ask a Doubt',       color: '#7C3AED', desc: 'Get step-by-step answers' },
          ].map(item => (
            <Link key={item.to} to={item.to} className="quick-action-card-rich">
              <div className="qa-icon-rich" style={{ background: `${item.color}18`, color: item.color }}>{createElement(item.icon, { size: 22 })}</div>
              <div className="qa-body">
                <div className="qa-label">{item.label}</div>
                <div className="qa-desc">{item.desc}</div>
              </div>
              <ChevronRight size={14} color="var(--text-subtle)" />
            </Link>
          ))}
        </div>
      </div>
    </div>
  )
}
