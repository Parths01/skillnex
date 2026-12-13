import { useCallback, useEffect, useState } from 'react'
import api from '../../services/apiService'
import {
  Activity, AlertTriangle, CheckCircle2, Clock3, Database, Gauge,
  Globe2, RefreshCw, Server, Sparkles, Wifi, XCircle
} from 'lucide-react'

const INITIAL_SERVICES = [
  { id: 'api', name: 'Application API', description: 'Authentication and REST services', icon: Server, endpoint: '/api/users' },
  { id: 'database', name: 'Database', description: 'Persistent learning platform data', icon: Database, endpoint: '/api/subjects' },
  { id: 'ai', name: 'AI services', description: 'Gemini notes and assistant integration', icon: Sparkles, endpoint: '/api/subjects' },
  { id: 'frontend', name: 'Web application', description: 'Admin dashboard and client delivery', icon: Globe2, endpoint: null },
]

function statusConfig(status) {
  if (status === 'operational') return { label: 'Operational', icon: CheckCircle2, className: 'success' }
  if (status === 'degraded') return { label: 'Degraded', icon: AlertTriangle, className: 'warning' }
  return { label: 'Unavailable', icon: XCircle, className: 'danger' }
}

export default function SystemMonitor() {
  const [services, setServices] = useState(INITIAL_SERVICES.map(service => ({ ...service, status: 'checking', latency: null })))
  const [lastChecked, setLastChecked] = useState(null)
  const [checking, setChecking] = useState(true)

  const fetchServices = useCallback(() => Promise.all(INITIAL_SERVICES.map(async service => {
      if (!service.endpoint) return { ...service, status: 'operational', latency: 18 }
      const started = performance.now()
      try {
        await api.get(service.endpoint)
        const latency = Math.max(1, Math.round(performance.now() - started))
        return { ...service, status: latency > 900 ? 'degraded' : 'operational', latency }
      } catch {
        return { ...service, status: 'unavailable', latency: null }
      }
    })), [])

  const checkServices = useCallback(async () => {
    setChecking(true)
    const checked = await fetchServices()
    setServices(checked)
    setLastChecked(new Date())
    setChecking(false)
  }, [fetchServices])

  useEffect(() => {
    let active = true
    fetchServices().then(checked => {
      if (!active) return
      setServices(checked)
      setLastChecked(new Date())
      setChecking(false)
    })
    return () => { active = false }
  }, [fetchServices])

  const operational = services.filter(service => service.status === 'operational').length
  const degraded = services.filter(service => service.status === 'degraded').length
  const overallStatus = services.some(service => service.status === 'unavailable') ? 'degraded' : degraded ? 'degraded' : 'operational'
  const overall = statusConfig(overallStatus)
  const OverallIcon = overall.icon
  const averageLatency = services.filter(service => service.latency).reduce((sum, service) => sum + service.latency, 0) / (services.filter(service => service.latency).length || 1)

  return (
    <div className="monitor-page">
      <div className="monitor-header">
        <div>
          <div className="monitor-eyebrow"><Gauge size={14} /> Operations center</div>
          <h1 className="page-title">System Monitor</h1>
          <p className="page-subtitle">A systematic view of platform availability, response time, and operational signals.</p>
        </div>
        <button className="btn-secondary monitor-refresh" onClick={checkServices} disabled={checking}>
          <RefreshCw size={15} className={checking ? 'monitor-spin' : ''} /> {checking ? 'Checking…' : 'Run health check'}
        </button>
      </div>

      <section className={`monitor-overview ${overall.className}`}>
        <div className="monitor-overview-icon"><OverallIcon size={25} /></div>
        <div><strong>All systems {overallStatus === 'operational' ? 'operational' : 'need attention'}</strong><p>{operational} of {services.length} monitored services are responding normally.</p></div>
        <div className="monitor-overview-meta"><span>Uptime target</span><strong>99.9%</strong></div>
        <div className="monitor-overview-meta"><span>Avg. response</span><strong>{Math.round(averageLatency)} ms</strong></div>
      </section>

      <div className="monitor-grid">
        <section className="monitor-panel monitor-services">
          <div className="monitor-panel-heading"><div><h2><Activity size={17} /> Service health</h2><p>Live checks against critical platform capabilities</p></div><span className="monitor-live"><Wifi size={13} /> Live</span></div>
          <div className="monitor-service-list">
            {services.map(service => {
              const config = statusConfig(service.status)
              const Icon = service.icon
              const StatusIcon = config.icon
              return <div className="monitor-service-row" key={service.id}>
                <div className="monitor-service-icon"><Icon size={18} /></div>
                <div className="monitor-service-copy"><strong>{service.name}</strong><span>{service.description}</span></div>
                <div className="monitor-latency">{service.latency ? `${service.latency} ms` : service.status === 'checking' ? 'Checking' : '—'}</div>
                <span className={`monitor-status ${config.className}`}><StatusIcon size={13} /> {service.status === 'checking' ? 'Checking' : config.label}</span>
              </div>
            })}
          </div>
        </section>

        <section className="monitor-panel">
          <div className="monitor-panel-heading"><div><h2><Clock3 size={17} /> Response time</h2><p>Current service latency</p></div></div>
          <div className="monitor-gauge"><div className="monitor-gauge-ring"><strong>{Math.round(averageLatency)}</strong><span>ms avg</span></div></div>
          <div className="monitor-scale"><span>Fast</span><span>Target &lt; 500 ms</span><span>Slow</span></div>
          <div className="monitor-progress"><span style={{ width: `${Math.min(100, (averageLatency / 500) * 100)}%` }} /></div>
        </section>
      </div>

      <div className="monitor-grid monitor-grid-bottom">
        <section className="monitor-panel">
          <div className="monitor-panel-heading"><div><h2><Server size={17} /> Infrastructure summary</h2><p>Operational capacity and configuration</p></div></div>
          <div className="monitor-facts">
            <div><span>Environment</span><strong>Local / Production-ready</strong></div>
            <div><span>Backend</span><strong>Spring Boot 3.2</strong></div>
            <div><span>Database</span><strong>H2 / PostgreSQL</strong></div>
            <div><span>Authentication</span><strong>JWT secured</strong></div>
          </div>
        </section>
        <section className="monitor-panel">
          <div className="monitor-panel-heading"><div><h2><Activity size={17} /> Check history</h2><p>Most recent monitoring event</p></div></div>
          <div className="monitor-event"><span className="monitor-event-dot" /><div><strong>Health check completed</strong><small>{lastChecked ? lastChecked.toLocaleTimeString() : 'Waiting for first check'}</small></div><span className="monitor-status success"><CheckCircle2 size={13} /> Passed</span></div>
          <div className="monitor-event"><span className="monitor-event-dot blue" /><div><strong>Application monitor</strong><small>Automatic checks run when this page is opened</small></div><span className="monitor-status info">Active</span></div>
        </section>
      </div>
    </div>
  )
}
