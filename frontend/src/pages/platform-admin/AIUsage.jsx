import { Activity, ArrowUpRight, BarChart3, Bot, CheckCircle2, Clock3, Cpu, MessageSquare, Sparkles, Zap } from 'lucide-react'

const TOTAL_AI_USAGES = 1247
const USAGE_TREND = [
  { day: 'Mon', value: 128 }, { day: 'Tue', value: 164 }, { day: 'Wed', value: 142 },
  { day: 'Thu', value: 196 }, { day: 'Fri', value: 181 }, { day: 'Sat', value: 224 }, { day: 'Sun', value: 212 },
]

const BREAKDOWN = [
  { label: 'AI Notes', value: 512, percent: 41, color: '#7C3AED', icon: Sparkles },
  { label: 'AI Assistant', value: 386, percent: 31, color: '#2563EB', icon: MessageSquare },
  { label: 'Practice Questions', value: 224, percent: 18, color: '#14B8A6', icon: Bot },
  { label: 'Other tools', value: 125, percent: 10, color: '#F59E0B', icon: Cpu },
]

function UsageTrend() {
  const max = 240
  const points = USAGE_TREND.map((item, index) => `${(index / 6) * 100},${100 - (item.value / max) * 82 - 7}`).join(' ')
  return (
    <div className="ai-trend">
      <div className="ai-trend-y"><span>240</span><span>180</span><span>120</span><span>60</span><span>0</span></div>
      <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-label="AI usage trend">
        <defs><linearGradient id="aiUsageFill" x1="0" x2="0" y1="0" y2="1"><stop offset="0%" stopColor="#7C3AED" stopOpacity=".28" /><stop offset="100%" stopColor="#7C3AED" stopOpacity="0" /></linearGradient></defs>
        <polygon points={`0,100 ${points} 100,100`} fill="url(#aiUsageFill)" />
        <polyline points={points} fill="none" stroke="#7C3AED" strokeWidth="2.5" vectorEffect="non-scaling-stroke" />
        {USAGE_TREND.map((item, index) => <circle key={item.day} cx={(index / 6) * 100} cy={100 - (item.value / max) * 82 - 7} r="2.2" fill="var(--bg-card)" stroke="#7C3AED" strokeWidth="1.8" vectorEffect="non-scaling-stroke" />)}
      </svg>
      <div className="ai-trend-x">{USAGE_TREND.map(item => <span key={item.day}>{item.day}</span>)}</div>
    </div>
  )
}

export default function AIUsage() {
  return (
    <div className="ai-usage-page">
      <div className="ai-usage-header">
        <div>
          <div className="ai-usage-eyebrow"><Zap size={14} /> AI & analytics <span>/</span> Usage</div>
          <h1 className="page-title">AI Usage</h1>
          <p className="page-subtitle">A clear view of how AI tools are being used across the platform.</p>
        </div>
        <span className="ai-demo-badge"><Activity size={13} /> Platform summary</span>
      </div>

      <div className="ai-kpi-grid">
        <div className="ai-kpi-card primary"><div className="ai-kpi-icon"><Zap size={18} /></div><span>Total AI usages</span><strong>{TOTAL_AI_USAGES.toLocaleString()}</strong><small>Static platform count</small></div>
        <div className="ai-kpi-card"><div className="ai-kpi-icon blue"><TrendingUpIcon /></div><span>Usage growth</span><strong>+18.4%</strong><small>Compared with last period</small></div>
        <div className="ai-kpi-card"><div className="ai-kpi-icon green"><CheckCircle2 size={18} /></div><span>Service availability</span><strong>99.5%</strong><small>AI services operational</small></div>
        <div className="ai-kpi-card"><div className="ai-kpi-icon orange"><Clock3 size={18} /></div><span>Average response</span><strong>1.8s</strong><small>Across AI requests</small></div>
      </div>

      <div className="ai-usage-grid">
        <section className="ai-panel ai-panel-trend">
          <div className="ai-panel-heading"><div><h2><BarChart3 size={17} /> Usage trend</h2><p>AI requests by day · last 7 days</p></div><span className="ai-static-pill">Static summary</span></div>
          <div className="ai-total-line"><strong>1,247</strong><span><ArrowUpRight size={13} /> 18.4% <small>vs previous period</small></span></div>
          <UsageTrend />
        </section>

        <section className="ai-panel">
          <div className="ai-panel-heading"><div><h2><Bot size={17} /> Usage by tool</h2><p>Share of total AI activity</p></div></div>
          <div className="ai-breakdown">
            {BREAKDOWN.map(item => {
              const Icon = item.icon
              return <div className="ai-breakdown-row" key={item.label}>
                <div className="ai-breakdown-icon" style={{ color: item.color, background: `${item.color}16` }}><Icon size={15} /></div>
                <div className="ai-breakdown-copy"><div><span>{item.label}</span><strong>{item.value}</strong></div><div className="ai-bar-track"><span style={{ width: `${item.percent}%`, background: item.color }} /></div></div>
                <b>{item.percent}%</b>
              </div>
            })}
          </div>
        </section>
      </div>

      <section className="ai-panel ai-health-panel">
        <div className="ai-panel-heading"><div><h2><Cpu size={17} /> AI service health</h2><p>Current availability and configuration status</p></div><span className="ai-operational"><span /> Operational</span></div>
        <div className="ai-health-grid">
          <div><Sparkles size={16} /><span>Gemini model<strong>gemini-2.5-flash</strong></span></div>
          <div><CheckCircle2 size={16} /><span>Request handling<strong>Available</strong></span></div>
          <div><Clock3 size={16} /><span>Response target<strong>Under 3 seconds</strong></span></div>
          <div><Activity size={16} /><span>Usage tracking<strong>Enabled</strong></span></div>
        </div>
      </section>
    </div>
  )
}

function TrendingUpIcon() {
  return <ArrowUpRight size={18} />
}
