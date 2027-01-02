import { createElement, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import CurriculumRecommendations from '../../components/ui/CurriculumRecommendations'
import { getProgressOverview, getExams, getMyDoubts, getSubjects } from '../../services/apiService'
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
  const [loading, setLoading]     = useState(true)
  const [loadErrors, setLoadErrors] = useState({})

  useEffect(() => {
    if (!user?.id) return
    let active = true
    const resources = [
      ['overview', getProgressOverview(user.id), setOverview, null],
      ['exams', getExams(), setExams, []],
      ['doubts', getMyDoubts(user.id), setDoubts, []],
      ['subjects', getSubjects(), setSubjects, []],
    ]
    Promise.allSettled(resources.map(([, request]) => request))
      .then(results => {
        if (!active) return
        const failures = {}
        results.forEach((result, index) => {
          const [key, , update, fallback] = resources[index]
          if (result.status === 'fulfilled') {
            update(result.value.data ?? fallback)
          } else {
            failures[key] = true
            update(fallback)
          }
        })
        setLoadErrors(failures)
        setLoading(false)
      })
    return () => { active = false }
  }, [user?.id])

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
        <p>Choose a study chapter, revisit course materials or review your learning progress.</p>
      </div>

      {Object.values(loadErrors).some(Boolean) && <div className="studio-dashboard-alert" role="alert">Some learning information could not be loaded. Refresh the page to try again.</div>}

      {/* ── Hero Banner ── */}
      <div className="role-hero hero-self">
        <div className="role-hero-content">
          <div className="role-hero-eyebrow">
            <Sparkles size={14} /> Your study workspace
          </div>
          <h2 className="role-hero-title">Start with your Study Library.</h2>
          <p className="role-hero-sub">
            Browse unified chapter notes, core concepts and practice material. Revisit teacher-created courses separately when you need them.
          </p>
          <div className="role-hero-actions">
            <Link to="/curriculum" className="hero-btn-primary">
              <Play size={15} /> Open Study Library
            </Link>
            <Link to="/assistant" className="hero-btn-ghost">
              <Brain size={15} /> AI Chat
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
            <div className="ring-sub">Tracked progress</div>
          </div>
        </div>
      </div>

      <div className="dashboard-section" style={{ padding: 0, border: 0, background: 'transparent' }}>
        <CurriculumRecommendations />
      </div>

      {/* ── Quick KPI Row ── */}
      <div className="stats-grid">
        {[
          { label: 'Course topics completed', value: loading ? '…' : topicsCompleted ?? '—', icon: BookOpen, sub: totalTopics == null ? 'Progress unavailable' : `${totalTopics} tracked topics` },
          { label: 'Active exams', value: loading ? '…' : loadErrors.exams ? '—' : activeExams, icon: ClipboardList, sub: loadErrors.exams ? 'Unavailable' : 'Ready to take' },
          { label: 'Open doubts', value: loading ? '…' : loadErrors.doubts ? '—' : openDoubts, icon: HelpCircle, sub: loadErrors.doubts ? 'Unavailable' : 'Awaiting answers' },
        ].map(item => (
          <div key={item.label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--primary-subtle)', color: 'var(--primary)' }}>{createElement(item.icon, { size: 22 })}</div>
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
            <h2 className="section-heading"><BarChart2 size={18} /> Course progress</h2>
            <Link to="/progress" className="section-link">View progress <ChevronRight size={14} /></Link>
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
            <h2 className="section-heading"><ClipboardList size={18} /> Available exams</h2>
            <Link to="/exams" className="section-link">All exams <ChevronRight size={14} /></Link>
          </div>
          {loading ? (
            <div className="section-loading"><div className="spinner-sm" /></div>
          ) : loadErrors.exams ? (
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
                      {exam.isProctored && <span className="proctored-tag">Monitored</span>}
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
            <h2 className="section-heading"><HelpCircle size={18} /> Doubts & teacher help</h2>
            <Link to="/doubts" className="section-link">View all <ChevronRight size={14} /></Link>
          </div>
          {loading ? (
            <div className="section-loading"><div className="spinner-sm" /></div>
          ) : loadErrors.doubts ? (
            <div className="section-empty"><p>Doubt information is unavailable.</p></div>
          ) : doubts.length === 0 ? (
            <div className="section-empty"><HelpCircle size={32} /><p>No doubts yet. Ask an academic question!</p>
              <Link to="/doubts" className="btn-primary-sm" style={{ marginTop: '10px' }}>Ask a doubt</Link>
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
        <h2 className="section-heading"><Target size={18} /> Other study tools</h2>
        <div className="quick-actions-grid">
          {[
            { to: '/my-learning', icon: BookOpen, label: 'Course Subjects', desc: 'Explore teacher-created courses and topics' },
            { to: '/subjects', icon: Brain, label: 'Subject Notes', desc: 'Access course materials and AI notes' },
            { to: '/exams', icon: ClipboardList, label: 'Exams', desc: 'Take timed assessments' },
            { to: '/doubts', icon: HelpCircle, label: 'Doubts & Teacher Help', desc: 'Academic questions and teacher follow-up' },
          ].map(item => (
            <Link key={item.to} to={item.to} className="quick-action-card-rich">
              <div className="qa-icon-rich" style={{ background: 'var(--primary-subtle)', color: 'var(--primary)' }}>{createElement(item.icon, { size: 22 })}</div>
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
