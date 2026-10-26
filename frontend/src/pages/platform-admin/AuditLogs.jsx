import { useMemo, useState } from 'react'
import {
  Activity, AlertTriangle, CheckCircle2, FileText, Info, Search,
  Shield, User, XCircle
} from 'lucide-react'

const AUDIT_LOGS = [
  { id: 1, action: 'User Login', actor: 'admin@skillnex.com', role: 'admin', detail: 'Successful login from 192.168.1.1', level: 'info', ts: '2026-08-29 23:12:01' },
  { id: 2, action: 'Platform Updated', actor: 'admin@skillnex.com', role: 'admin', detail: 'Updated learning platform settings', level: 'success', ts: '2026-08-29 22:45:00' },
  { id: 3, action: 'Exam Created', actor: 'amit.teacher@skillnex.com', role: 'teacher', detail: 'Created: Mathematics Mid-Term Exam', level: 'info', ts: '2026-08-29 21:30:15' },
  { id: 4, action: 'Proctoring Violation', actor: 'student1@gmail.com', role: 'student', detail: 'Tab switch detected during exam #1', level: 'warning', ts: '2026-08-29 21:15:44' },
  { id: 5, action: 'Doubt Answered', actor: 'rohit.teacher@skillnex.com', role: 'teacher', detail: 'Answered doubt #3 for student', level: 'info', ts: '2026-08-29 20:55:12' },
  { id: 6, action: 'Exam Submitted', actor: 'student@skillnex.com', role: 'student', detail: 'Submitted: Mathematics Mid-Term. Score: 47', level: 'success', ts: '2026-08-29 20:30:00' },
  { id: 7, action: 'User Registered', actor: 'system', role: 'system', detail: 'New student account created', level: 'info', ts: '2026-08-29 19:00:00' },
  { id: 8, action: 'AI Note Generated', actor: 'student@skillnex.com', role: 'student', detail: 'AI notes generated for: Quadratic Equations', level: 'info', ts: '2026-08-29 18:45:33' },
  { id: 9, action: 'Login Failed', actor: 'unknown@example.com', role: 'unknown', detail: 'Invalid credentials. Attempt blocked.', level: 'danger', ts: '2026-08-29 17:30:00' },
  { id: 10, action: 'Class Created', actor: 'admin@college.edu', role: 'admin', detail: 'Created: Class 10 - A', level: 'info', ts: '2026-08-28 15:00:00' },
]

const LEVEL_CONFIG = {
  success: { label: 'Success', color: '#059669', icon: CheckCircle2 },
  info: { label: 'Info', color: '#2563EB', icon: Info },
  warning: { label: 'Warning', color: '#D97706', icon: AlertTriangle },
  danger: { label: 'Critical', color: '#DC2626', icon: XCircle },
}

export default function AuditLogs() {
  const [filter, setFilter] = useState('all')
  const [search, setSearch] = useState('')

  const counts = useMemo(() => ({
    total: AUDIT_LOGS.length,
    success: AUDIT_LOGS.filter(log => log.level === 'success').length,
    info: AUDIT_LOGS.filter(log => log.level === 'info').length,
    warning: AUDIT_LOGS.filter(log => log.level === 'warning').length,
    danger: AUDIT_LOGS.filter(log => log.level === 'danger').length,
  }), [])

  const filtered = AUDIT_LOGS.filter(log => {
    const query = search.trim().toLowerCase()
    const matchesFilter = filter === 'all' || log.level === filter
    const matchesSearch = !query || [log.action, log.actor, log.detail, log.role].some(value => value.toLowerCase().includes(query))
    return matchesFilter && matchesSearch
  })

  return (
    <div className="audit-page">
      <div className="audit-header">
        <div>
          <div className="audit-eyebrow"><Shield size={14} /> System <span>/</span> Security & compliance</div>
          <h1 className="page-title">Audit Logs</h1>
          <p className="page-subtitle">Review platform activity, security events, and administrative actions.</p>
        </div>
        <span className="audit-secure-badge"><Shield size={13} /> Protected activity log</span>
      </div>

      <div className="audit-summary-grid">
        <div><span className="audit-summary-icon blue"><Activity size={17} /></span><div><small>Total events</small><strong>{counts.total}</strong><em>Recorded activities</em></div></div>
        <div><span className="audit-summary-icon green"><CheckCircle2 size={17} /></span><div><small>Successful</small><strong>{counts.success}</strong><em>Completed actions</em></div></div>
        <div><span className="audit-summary-icon orange"><AlertTriangle size={17} /></span><div><small>Warnings</small><strong>{counts.warning}</strong><em>Need review</em></div></div>
        <div><span className="audit-summary-icon red"><XCircle size={17} /></span><div><small>Critical events</small><strong>{counts.danger}</strong><em>Security exceptions</em></div></div>
      </div>

      <section className="audit-panel">
        <div className="audit-panel-heading">
          <div><h2><FileText size={17} /> Activity stream</h2><p>Latest platform events and security signals</p></div>
          <span className="audit-stream-status"><span /> Monitoring</span>
        </div>
        <div className="audit-toolbar">
          <div className="audit-search"><Search size={15} /><input placeholder="Search events, actors, or details…" value={search} onChange={event => setSearch(event.target.value)} /></div>
          <div className="audit-filters">
            {['all', 'success', 'info', 'warning', 'danger'].map(level => <button key={level} className={filter === level ? 'active' : ''} onClick={() => setFilter(level)}>{level === 'all' ? 'All events' : LEVEL_CONFIG[level].label} <span>{level === 'all' ? counts.total : counts[level]}</span></button>)}
          </div>
        </div>
        <div className="audit-list">
          {filtered.map(log => {
            const config = LEVEL_CONFIG[log.level]
            const LogIcon = config.icon
            return <article className="audit-event" key={log.id}>
              <div className="audit-event-line"><span className={`audit-event-icon ${log.level}`}><LogIcon size={16} /></span></div>
              <div className="audit-event-body"><div className="audit-event-title"><strong>{log.action}</strong><span className={`audit-level ${log.level}`}>{config.label}</span></div><p>{log.detail}</p><div className="audit-event-meta"><span><User size={12} /> {log.actor}</span><span>{log.role}</span><time>{log.ts}</time></div></div>
            </article>
          })}
          {filtered.length === 0 && <div className="audit-empty"><Search size={24} /><strong>No matching events</strong><span>Try another search or severity filter.</span></div>}
        </div>
      </section>
    </div>
  )
}
