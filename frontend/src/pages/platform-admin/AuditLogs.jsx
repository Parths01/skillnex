import { useState } from 'react'
import { Activity, AlertTriangle, CheckCircle2, FileText, RefreshCw, Search, Shield, XCircle } from 'lucide-react'
import useTelemetry from './useTelemetry'
const LEVELS = {
  success: { label: 'Success', icon: CheckCircle2 },
  warning: { label: 'Client error', icon: AlertTriangle },
  danger: { label: 'Server error', icon: XCircle },
  info: { label: 'Other', icon: Activity },
}
function level(status) { return status >= 500 ? 'danger' : status >= 400 ? 'warning' : status >= 200 && status < 300 ? 'success' : 'info' }
export default function AuditLogs() {
  const { data, loading, error, refresh } = useTelemetry()
  const [filter, setFilter] = useState('all')
  const [search, setSearch] = useState('')
  const events = data?.recentEvents || []
  const filtered = events.filter(e => (filter === 'all' || level(e.status) === filter) &&
     [e.category, e.role, e.method, String(e.status)].some(text => text.toLowerCase().includes(search.trim().toLowerCase())))
  return <div className="audit-page">
    <div className="audit-header"><div><div className="audit-eyebrow"><Shield size={14}/> System / Activity</div><h1 className="page-title">Audit Logs</h1><p className="page-subtitle">Most recent 100 tracked application mutations, not a complete security or user-action audit. Request bodies, account identities and credentials are not recorded; security-layer denials may not appear.</p></div><button className="btn-secondary" onClick={refresh} disabled={loading}><RefreshCw size={14}/> Refresh</button></div>
    {loading && <p role="status">Loading events…</p>}
    {error && <p role="alert">Activity logs are unavailable. Try refreshing.</p>}
    {data && <section className="audit-panel">
      <div className="audit-panel-heading"><div><h2><FileText size={17}/> Activity stream</h2><p>{events.length} recorded events · up to 30-day retention</p></div></div>
      <div className="audit-toolbar"><div className="audit-search"><Search size={15}/><input aria-label="Search activity" placeholder="Search requests, roles or status…" value={search} onChange={e => setSearch(e.target.value)}/></div>
      <div className="audit-filters">{['all', ...Object.keys(LEVELS)].map(key => <button key={key} className={filter === key ? 'active' : ''} onClick={() => setFilter(key)}>{key === 'all' ? 'All' : LEVELS[key].label} <span>{key === 'all' ? events.length : events.filter(e => level(e.status) === key).length}</span></button>)}</div></div>
      <div className="audit-list">{filtered.map(event => {
        const severity = level(event.status)
        const Icon = LEVELS[severity].icon
        return <article className="audit-event" key={event.id}><div className="audit-event-line"><span className={'audit-event-icon ' + severity}><Icon size={16}/></span></div><div className="audit-event-body"><div className="audit-event-title"><strong>{event.category}</strong><span className={'audit-level ' + severity}>{LEVELS[severity].label}</span></div><p>{event.method} · HTTP {event.status} · {event.durationMs} ms</p><div className="audit-event-meta"><span>{event.role}</span><time dateTime={event.timestamp}>{new Date(event.timestamp).toLocaleString()}</time></div></div></article>
      })}{!filtered.length && <div className="audit-empty"><Search size={24}/><strong>{events.length ? 'No matching events' : 'No activity recorded yet'}</strong></div>}</div>
    </section>}
  </div>
}
