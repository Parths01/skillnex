import { Link } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import { Activity, Bell, BookOpen, ClipboardList, GraduationCap, RefreshCw, Shield, Users, Zap } from 'lucide-react'
import useTelemetry from './useTelemetry'
export default function PlatformDashboard() {
  const { userFullName } = useAuth()
  const { data, loading, error, refresh } = useTelemetry()
  const max = Math.max(1, ...(data?.trend || []).map(d => d.events))
  return <div className="bi-page">
    <div className="bi-toolbar"><div><div className="bi-breadcrumb"><Shield size={14}/> Admin workspace / Overview</div><h1 className="bi-title">Welcome, {(userFullName || 'Admin').split(' ')[0]}</h1><p className="bi-subtitle">Point-in-time platform totals and recorded application activity.</p></div><button className="bi-control" onClick={refresh} disabled={loading}><RefreshCw size={14}/> Refresh</button></div>
    {loading && <p role="status">Loading platform metrics…</p>}
    {error && <p role="alert">Platform metrics are unavailable. Try refreshing.</p>}
    {data && <>
      <div className="ai-kpi-grid">
        {[[Users, 'Total users', data.counts.users, 'Active accounts: ' + data.counts.activeUsers], [GraduationCap, 'Classes', data.counts.classes ?? '—', 'Active enrolled learners: ' + (data.counts.enrolledLearners ?? '—')], [BookOpen, 'Subjects', data.counts.subjects, 'All subjects'], [ClipboardList, 'Exams', data.counts.exams, 'Recorded active status: ' + data.counts.activeExams], [Zap, 'AI tool requests', data.aiRequests, 'Last seven UTC days']].map(item => { const [Icon, label, value, detail] = item; return <div className="ai-kpi-card" key={label}><div className="ai-kpi-icon"><Icon size={18}/></div><span>{label}</span><strong>{value}</strong><small>{detail}</small></div> })}
      </div>
      <div className="ai-usage-grid">
        <section className="ai-panel"><div className="ai-panel-heading"><h2><Activity size={17}/> Activity over seven days</h2></div><p>Recorded mutation requests, not unique active learners.</p>{data.trend.map(d => <div className="ai-breakdown-row" key={d.day}><div className="ai-breakdown-copy"><div><span>{d.day}</span><strong>{d.events}</strong></div><div className="ai-bar-track"><span style={{width: 100*d.events/max + '%', background: '#2563EB'}}/></div></div></div>)}</section>
        <section className="ai-panel"><div className="ai-panel-heading"><h2><Users size={17}/> Accounts by role</h2></div>{['student','teacher','admin'].map(role => <div className="ai-breakdown-row" key={role}><div className="ai-breakdown-copy"><div><span>{role}</span><strong>{data.counts[role]}</strong></div><div className="ai-bar-track"><span style={{width: 100*data.counts[role]/Math.max(1,data.counts.users) + '%', background: '#14B8A6'}}/></div></div></div>)}</section>
      </div>
      <section className="ai-panel"><h2><Bell size={17}/> Platform status</h2><p>Database {data.health.database ? 'responding' : 'unavailable'} · Gemini {data.health.aiConfigured ? 'configured (not tested)' : 'not configured'}</p><div style={{display: "flex", gap: 16, flexWrap: "wrap"}}><Link to="/system">View system monitor</Link><Link to="/admin-classes">Browse class rosters</Link><Link to="/subjects">Manage classes, enrollment and subjects</Link></div></section>
    </>}
  </div>
}
