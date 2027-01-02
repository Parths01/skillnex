import { Activity, Database, Gauge, RefreshCw, Server, Sparkles, Globe2 } from 'lucide-react'
import useTelemetry from './useTelemetry'
export default function SystemMonitor() {
  const { data, loading, error, latency, refresh } = useTelemetry('health')
  const services = [
    { name: 'Application API', description: 'Response to admin health endpoint', icon: Server, status: loading ? 'Checking' : error ? 'Unavailable' : 'Responding', detail: latency == null ? '—' : latency + ' ms' },
    { name: 'Database', description: 'Direct SELECT 1 connectivity check', icon: Database, status: data ? data.database ? 'Responding' : 'Unavailable' : 'Unknown', detail: data?.databaseMs == null ? '—' : data.databaseMs + ' ms' },
    { name: 'AI services', description: 'Configuration only; provider health not checked', icon: Sparkles, status: data ? data.aiConfigured ? 'Configured' : 'Not configured' : 'Unknown', detail: data?.model || '—' },
    { name: 'Web application', description: 'This browser rendered the page', icon: Globe2, status: 'Loaded', detail: '—' },
  ]
  return <div className="monitor-page"><div className="monitor-header"><div><div className="monitor-eyebrow"><Gauge size={14}/> Operations center</div><h1 className="page-title">System Monitor</h1><p className="page-subtitle">Point-in-time checks. No external uptime or AI provider monitoring is configured.</p></div><button className="btn-secondary monitor-refresh" onClick={refresh} disabled={loading}><RefreshCw size={15}/> Run health check</button></div>
    {error && <p role="alert">Health endpoint unavailable. Database and AI status are unknown.</p>}
    <section className="monitor-panel monitor-services"><div className="monitor-panel-heading"><div><h2><Activity size={17}/> Service health</h2><p>Last check: {loading ? 'Checking…' : data ? new Date(data.checkedAt).toLocaleString() : '—'}</p></div></div>
    <div className="monitor-service-list">{services.map(s => <div className="monitor-service-row" key={s.name}><div className="monitor-service-icon"><s.icon size={18}/></div><div className="monitor-service-copy"><strong>{s.name}</strong><span>{s.description}</span></div><div className="monitor-latency">{s.detail}</div><span className={'monitor-status ' + (s.status === 'Responding' || s.status === 'Loaded' ? 'success' : s.status === 'Unavailable' ? 'danger' : 'warning')}>{s.status}</span></div>)}</div></section>
  </div>
}
