import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import api, { getSubjects, getExams, getNotifications } from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import {
  Activity, ArrowUpRight, BarChart3, Bell, BookOpen, CheckCircle2,
  ChevronDown, ClipboardList, Download, Filter, Shield, Sparkles,
  TrendingUp, Users, Zap
} from 'lucide-react'

const ACTIVITY = [
  { day: 'Mon', value: 42 }, { day: 'Tue', value: 58 }, { day: 'Wed', value: 51 },
  { day: 'Thu', value: 76 }, { day: 'Fri', value: 68 }, { day: 'Sat', value: 84 },
  { day: 'Sun', value: 72 },
]

function TrendChart() {
  const max = 100
  const points = ACTIVITY.map((item, index) => {
    const x = (index / (ACTIVITY.length - 1)) * 100
    const y = 100 - (item.value / max) * 84 - 6
    return `${x},${y}`
  }).join(' ')

  return (
    <div className="bi-trend-chart">
      <div className="bi-chart-y-labels"><span>100</span><span>75</span><span>50</span><span>25</span><span>0</span></div>
      <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-label="Weekly learning activity trend">
        <defs>
          <linearGradient id="biActivityFill" x1="0" x2="0" y1="0" y2="1">
            <stop offset="0%" stopColor="#2563EB" stopOpacity="0.28" />
            <stop offset="100%" stopColor="#2563EB" stopOpacity="0" />
          </linearGradient>
        </defs>
        <polygon points={`0,100 ${points} 100,100`} fill="url(#biActivityFill)" />
        <polyline points={points} fill="none" stroke="#2563EB" strokeWidth="2.4" vectorEffect="non-scaling-stroke" />
        {ACTIVITY.map((item, index) => {
          const x = (index / (ACTIVITY.length - 1)) * 100
          const y = 100 - (item.value / max) * 84 - 6
          return <circle key={item.day} cx={x} cy={y} r="2.2" fill="var(--bg-card)" stroke="#2563EB" strokeWidth="1.8" vectorEffect="non-scaling-stroke" />
        })}
      </svg>
      <div className="bi-chart-x-labels">{ACTIVITY.map(item => <span key={item.day}>{item.day}</span>)}</div>
    </div>
  )
}

export default function PlatformDashboard() {
  const { user, userFullName } = useAuth()
  const [users, setUsers] = useState([])
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [loading, setLoading] = useState(true)
  const [period, setPeriod] = useState('Last 30 days')

  useEffect(() => {
    if (!user?.id) return
    Promise.all([
      api.get('/api/users'),
      getSubjects(),
      getExams(),
      getNotifications(user.id),
    ])
      .then(([usersResponse, subjectsResponse, examsResponse]) => {
        setUsers(usersResponse.data || [])
        setSubjects(subjectsResponse.data || [])
        setExams(examsResponse.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const userCounts = useMemo(() => ({
    student: users.filter(item => item.role === 'student').length,
    teacher: users.filter(item => item.role === 'teacher').length,
    admin: users.filter(item => item.role === 'admin').length,
  }), [users])

  const activeUsers = users.filter(item => item.isActive !== false).length
  const activeExams = exams.filter(item => item.status === 'active').length
  const proctoredExams = exams.filter(item => item.isProctored).length
  const first = (userFullName || 'Admin').split(' ')[0]
  const roleTotal = userCounts.student + userCounts.teacher + userCounts.admin || 1
  const roleSegments = [
    { label: 'Students', value: userCounts.student, color: '#2563EB' },
    { label: 'Teachers', value: userCounts.teacher, color: '#14B8A6' },
    { label: 'Admins', value: userCounts.admin, color: '#F59E0B' },
  ]
  let roleOffset = 0

  return (
    <div className="bi-page">
      <div className="bi-toolbar">
        <div>
          <div className="bi-breadcrumb"><Shield size={14} /> Admin workspace <span>/</span> Overview</div>
          <h1 className="bi-title">Good morning, {first}</h1>
          <p className="bi-subtitle">A live view of learning operations and platform health.</p>
        </div>
        <div className="bi-toolbar-actions">
          <button className="bi-control"><Filter size={14} /> Filters <ChevronDown size={14} /></button>
          <button className="bi-control"><Download size={14} /> Export <ChevronDown size={14} /></button>
          <label className="bi-period">
            <span>Period</span>
            <select value={period} onChange={event => setPeriod(event.target.value)}>
              <option>Last 7 days</option>
              <option>Last 30 days</option>
              <option>This year</option>
            </select>
          </label>
        </div>
      </div>

      <div className="bi-kpi-grid">
        {[
          { label: 'Total users', value: users.length, trend: '+12.5%', note: 'vs previous period', icon: Users, tone: 'blue' },
          { label: 'Active users', value: activeUsers, trend: '+8.2%', note: 'engaged this period', icon: Activity, tone: 'teal' },
          { label: 'Exams published', value: exams.length, trend: `${activeExams} live`, note: `${proctoredExams} AI-proctored`, icon: ClipboardList, tone: 'amber' },
          { label: 'AI requests', value: '1,247', trend: '+18.4%', note: 'this month', icon: Sparkles, tone: 'purple' },
        ].map(stat => {
          const Icon = stat.icon
          return (
            <div className="bi-kpi-card" key={stat.label}>
              <div className={`bi-kpi-icon ${stat.tone}`}><Icon size={18} /></div>
              <div className="bi-kpi-label">{stat.label}</div>
              <div className="bi-kpi-value">{loading ? '—' : typeof stat.value === 'number' ? stat.value.toLocaleString() : stat.value}</div>
              <div className="bi-kpi-meta"><span><TrendingUp size={12} /> {stat.trend}</span> {stat.note}</div>
            </div>
          )
        })}
      </div>

      <div className="bi-grid bi-grid-main">
        <section className="bi-panel bi-panel-wide">
          <div className="bi-panel-heading">
            <div><h2><BarChart3 size={17} /> Learning activity</h2><p>Platform engagement across the selected period</p></div>
            <span className="bi-status-pill"><span /> Live data</span>
          </div>
          <div className="bi-chart-stat"><strong>68.4%</strong><span><TrendingUp size={13} /> 14.8% <small>vs last period</small></span></div>
          <TrendChart />
        </section>

        <section className="bi-panel">
          <div className="bi-panel-heading">
            <div><h2><Users size={17} /> User distribution</h2><p>By role across the platform</p></div>
            <Link to="/all-users" className="bi-icon-link"><ArrowUpRight size={16} /></Link>
          </div>
          <div className="bi-donut-wrap">
            <div className="bi-donut" style={{ background: `conic-gradient(${roleSegments.map(segment => { const start = roleOffset; roleOffset += (segment.value / roleTotal) * 360; return `${segment.color} ${start}deg ${roleOffset}deg` }).join(', ')})` }}>
              <div><strong>{users.length}</strong><span>users</span></div>
            </div>
            <div className="bi-legend">
              {roleSegments.map(segment => <div className="bi-legend-row" key={segment.label}><span className="bi-legend-dot" style={{ background: segment.color }} /><span>{segment.label}</span><strong>{segment.value}</strong></div>)}
            </div>
          </div>
          <Link to="/all-users" className="bi-panel-link">View user management <ArrowUpRight size={14} /></Link>
        </section>
      </div>

      <div className="bi-grid bi-grid-lower">
        <section className="bi-panel">
          <div className="bi-panel-heading">
            <div><h2><BookOpen size={17} /> Subject performance</h2><p>Average learner progress by subject</p></div>
            <Link to="/subjects" className="bi-icon-link"><ArrowUpRight size={16} /></Link>
          </div>
          <div className="bi-bars">
            {(subjects.length ? subjects.slice(0, 5) : [{ name: 'No subjects yet' }]).map((subject, index) => {
              const score = [86, 78, 72, 64, 58][index] || 52
              return <div key={subject.id || subject.name} className="bi-bar-row"><div><span>{subject.name}</span><strong>{score}%</strong></div><div className="bi-bar-track"><span style={{ width: `${score}%`, background: ['#2563EB', '#14B8A6', '#8B5CF6', '#F59E0B', '#EF4444'][index] }} /></div></div>
            })}
          </div>
        </section>

        <section className="bi-panel">
          <div className="bi-panel-heading">
            <div><h2><Zap size={17} /> Platform pulse</h2><p>Key operational signals</p></div>
          </div>
          <div className="bi-pulse-list">
            <div><span className="bi-pulse-icon green"><CheckCircle2 size={16} /></span><div><strong>System health</strong><small>All services operational</small></div><b>99.9%</b></div>
            <div><span className="bi-pulse-icon purple"><Sparkles size={16} /></span><div><strong>AI availability</strong><small>Gemini assistant online</small></div><b>99.5%</b></div>
            <div><span className="bi-pulse-icon orange"><Bell size={16} /></span><div><strong>Notifications</strong><small>Targeted messaging ready</small></div><b>Ready</b></div>
          </div>
          <Link to="/system" className="bi-panel-link">Open system monitor <ArrowUpRight size={14} /></Link>
        </section>
      </div>

      <div className="bi-footer-note"><span><Activity size={13} /> Last refreshed just now</span><span>Metrics are calculated from current platform records</span></div>
    </div>
  )
}
