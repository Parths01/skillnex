import { Activity, BarChart3, Bot, Clock3, RefreshCw, Zap } from 'lucide-react'
import useTelemetry from './useTelemetry'

export default function AIUsage() {
  const { data, loading, error, refresh } = useTelemetry()
  const max = Math.max(1, ...(data?.trend || []).map(day => day.ai))
  return (
    <div className="ai-usage-page">
      <div className="ai-usage-header">
        <div><div className="ai-usage-eyebrow"><Zap size={14} /> AI & analytics / Usage</div><h1 className="page-title">AI Usage</h1><p className="page-subtitle">Recorded AI tool API requests over the last seven UTC days, including failed requests and fallback responses.</p></div>
        <button className="btn-secondary" onClick={refresh} disabled={loading}><RefreshCw size={14}/> Refresh</button>
      </div>
      {loading && <p role="status">Loading recorded activity…</p>}
      {error && <p role="alert">AI telemetry is unavailable. Try refreshing.</p>}
      {data && <>
        <div className="ai-kpi-grid">
          <div className="ai-kpi-card primary"><div className="ai-kpi-icon"><Zap size={18}/></div><span>AI tool requests</span><strong>{data.aiRequests}</strong><small>Last seven days</small></div>
          <div className="ai-kpi-card"><div className="ai-kpi-icon blue"><Clock3 size={18}/></div><span>Average API response</span><strong>{data.averageAiMs == null ? '—' : Math.round(data.averageAiMs) + ' ms'}</strong><small>Application requests, not provider latency</small></div>
          <div className="ai-kpi-card"><div className="ai-kpi-icon green"><Bot size={18}/></div><span>Gemini configuration</span><strong>{data.health.aiConfigured ? 'Configured' : 'Not configured'}</strong><small>Provider availability not tested</small></div>
          <div className="ai-kpi-card"><div className="ai-kpi-icon orange"><Activity size={18}/></div><span>HTTP error responses</span><strong>{data.aiErrorResponses ?? "—"}</strong><small>Recorded 4xx/5xx application responses</small></div>
        </div>
        <div className="ai-usage-grid">
          <section className="ai-panel"><div className="ai-panel-heading"><h2><BarChart3 size={17}/> Requests by day</h2></div>
            {data.trend.map(day => <div className="ai-breakdown-row" key={day.day}><div className="ai-breakdown-copy"><div><span>{day.day}</span><strong>{day.ai}</strong></div><div className="ai-bar-track"><span style={{ width: (100 * day.ai / max) + '%', background: '#7C3AED' }}/></div></div></div>)}
          </section>
          <section className="ai-panel"><div className="ai-panel-heading"><h2><Bot size={17}/> Requests by tool</h2></div>
            {Object.entries(data.aiBreakdown).map(([label, value]) => <div className="ai-breakdown-row" key={label}><div className="ai-breakdown-copy"><div><span>{label}</span><strong>{value}</strong></div><div className="ai-bar-track"><span style={{width: (100 * value / Math.max(1, data.aiRequests)) + '%', background: '#2563EB'}}/></div></div></div>)}
            {!data.aiRequests && <p>No AI activity recorded yet.</p>}
          </section>
        </div>
        <section className="ai-panel"><h2>AI service configuration</h2><p>Model: {data.health.model}. Requests returning HTTP 2xx: {data.aiSuccessfulResponses ?? "—"} (may include cached or fallback responses). Study-only AI and local quota safeguards remain enabled. This page does not contact Gemini, report provider billing/token usage, or imply availability.</p></section>
      </>}
    </div>
  )
}
