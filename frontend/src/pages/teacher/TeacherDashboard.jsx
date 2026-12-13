import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import api, { getClasses, getExams, getNotifications, getSubjects } from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import {
  ArrowUpRight, BarChart3, Bell, BookOpen, CheckCircle2, ChevronRight,
  ClipboardList, Clock3, GraduationCap, HelpCircle, MessageSquare,
  PenSquare, Play, Sparkles, Users
} from 'lucide-react'

const WEEKLY_ACTIVITY = [42, 58, 51, 76, 68, 84, 72]

function greeting() {
  const hour = new Date().getHours()
  return hour < 12 ? 'morning' : hour < 17 ? 'afternoon' : 'evening'
}

function ActivityChart() {
  const points = WEEKLY_ACTIVITY.map((value, index) => `${(index / 6) * 100},${100 - value - 5}`).join(' ')
  return <div className="teacher-chart">
    <div className="teacher-chart-y"><span>100</span><span>75</span><span>50</span><span>25</span><span>0</span></div>
    <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-label="Weekly teaching activity">
      <defs><linearGradient id="teacherActivityFill" x1="0" x2="0" y1="0" y2="1"><stop offset="0%" stopColor="#059669" stopOpacity=".25" /><stop offset="100%" stopColor="#059669" stopOpacity="0" /></linearGradient></defs>
      <polygon points={`0,100 ${points} 100,100`} fill="url(#teacherActivityFill)" />
      <polyline points={points} fill="none" stroke="#059669" strokeWidth="2.5" vectorEffect="non-scaling-stroke" />
      {WEEKLY_ACTIVITY.map((value, index) => <circle key={index} cx={(index / 6) * 100} cy={100 - value - 5} r="2.2" fill="var(--bg-card)" stroke="#059669" strokeWidth="1.8" vectorEffect="non-scaling-stroke" />)}
    </svg>
    <div className="teacher-chart-x">{['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(day => <span key={day}>{day}</span>)}</div>
  </div>
}

export default function TeacherDashboard() {
  const { user, userFullName } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [classes, setClasses] = useState([])
  const [doubts, setDoubts] = useState([])
  const [unread, setUnread] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!user?.id) return
    Promise.all([getSubjects(), getExams(), getClasses(), api.get('/api/doubts'), getNotifications(user.id)])
      .then(([subjectsResponse, examsResponse, classesResponse, doubtsResponse, notificationsResponse]) => {
        setSubjects((subjectsResponse.data || []).filter(item => item.teacherId === user.id))
        setExams((examsResponse.data || []).filter(item => item.createdBy === user.id))
        setClasses(classesResponse.data || [])
        setDoubts(doubtsResponse.data || [])
        setUnread((notificationsResponse.data || []).filter(item => !item.isRead).length)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const activeExams = exams.filter(exam => exam.status === 'active')
  const openDoubts = doubts.filter(doubt => doubt.status !== 'answered').length
  const first = (userFullName || 'Teacher').split(' ')[0]
  const recentExams = useMemo(() => activeExams.slice(0, 3), [activeExams])
  const workflowSteps = [
    { title: 'AI drafts', text: 'Generate notes, examples, and question ideas.', icon: Sparkles, color: '#7C3AED' },
    { title: 'You review', text: 'Add context, correct errors, and approve content.', icon: CheckCircle2, color: '#059669' },
    { title: 'You assess', text: 'Create fair exams and meaningful feedback.', icon: ClipboardList, color: '#2563EB' },
    { title: 'You mentor', text: 'Support learners where automation cannot.', icon: MessageSquare, color: '#D97706' },
  ]

  return <div className="teacher-workspace">
    <div className="teacher-workspace-header">
      <div>
        <div className="teacher-eyebrow"><GraduationCap size={14} /> Teaching workspace <span>/</span> Overview</div>
        <h1>Good {greeting()}, {first}</h1>
        <p>Everything you need to plan lessons, assess learners, and support your classes.</p>
      </div>
      <div className="teacher-header-actions"><Link to="/assistant" className="teacher-outline-btn"><Sparkles size={15} /> AI Workspace</Link><Link to="/exams/create" className="teacher-primary-btn"><PenSquare size={15} /> Create exam</Link></div>
    </div>

    <div className="teacher-kpi-grid">
      {[
        { label: 'My subjects', value: subjects.length, note: 'Assigned courses', icon: BookOpen, tone: 'green' },
        { label: 'My classes', value: classes.length, note: 'Teaching groups', icon: Users, tone: 'blue' },
        { label: 'Active exams', value: activeExams.length, note: `${exams.length} total exams`, icon: ClipboardList, tone: 'purple' },
        { label: 'Open doubts', value: openDoubts, note: `${unread} unread notifications`, icon: HelpCircle, tone: 'orange' },
      ].map(stat => { const Icon = stat.icon; return <div className="teacher-kpi" key={stat.label}><div className={`teacher-kpi-icon ${stat.tone}`}><Icon size={18} /></div><span>{stat.label}</span><strong>{loading ? '—' : stat.value}</strong><small>{stat.note}</small></div> })}
    </div>

    <div className="teacher-grid teacher-grid-main">
      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><BarChart3 size={17} /> Teaching activity</h2><p>Weekly engagement across your teaching workspace</p></div><span className="teacher-live"><span /> Live summary</span></div>
        <div className="teacher-chart-stat"><strong>68.4%</strong><span><ArrowUpRight size={13} /> 12.8% <small>vs last week</small></span></div>
        <ActivityChart />
      </section>
      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><Play size={17} /> Active assessments</h2><p>Exams currently available to learners</p></div><Link to="/exams" className="teacher-icon-link"><ArrowUpRight size={16} /></Link></div>
        {recentExams.length === 0 ? <div className="teacher-empty"><Clock3 size={25} /><span>No active exams</span><Link to="/exams/create">Create your first exam</Link></div> : <div className="teacher-exam-list">{recentExams.map(exam => <div className="teacher-exam-row" key={exam.id}><span className="teacher-exam-icon"><Play size={14} /></span><div><strong>{exam.title}</strong><small>{exam.durationMinutes} min · {exam.totalMarks} marks</small></div><span className="teacher-status">Live</span></div>)}</div>}
      </section>
    </div>

    <div className="teacher-grid teacher-grid-lower">
      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><BookOpen size={17} /> My subjects</h2><p>Quick access to assigned curriculum</p></div><Link to="/subjects" className="teacher-panel-link">View all <ChevronRight size={13} /></Link></div>
        <div className="teacher-subject-list">{subjects.slice(0, 4).map((subject, index) => <Link className="teacher-subject-row" to={`/subjects/${subject.id}`} key={subject.id}><span style={{ background: ['#059669', '#2563EB', '#7C3AED', '#D97706'][index % 4] }} /><div><strong>{subject.name}</strong><small>{subject.description || 'Learning resources and topics'}</small></div><ChevronRight size={14} /></Link>)}{!subjects.length && <div className="teacher-empty"><BookOpen size={24} /><span>No subjects assigned yet</span></div>}</div>
      </section>
      <section className="teacher-panel">
        <div className="teacher-panel-heading"><div><h2><MessageSquare size={17} /> Student support</h2><p>Keep learner questions moving</p></div><Link to="/doubts" className="teacher-icon-link"><ArrowUpRight size={16} /></Link></div>
        <div className="teacher-support-list"><div><span className="teacher-support-icon orange"><HelpCircle size={16} /></span><div><strong>{openDoubts} open doubts</strong><small>Waiting for your response</small></div><Link to="/doubts">Answer</Link></div><div><span className="teacher-support-icon blue"><Bell size={16} /></span><div><strong>{unread} notifications</strong><small>Updates needing attention</small></div><Link to="/notifications">Review</Link></div><div><span className="teacher-support-icon green"><CheckCircle2 size={16} /></span><div><strong>Student progress</strong><small>Review performance reports</small></div><Link to="/analytics">Open</Link></div></div>
      </section>
    </div>

    <section className="teacher-panel teacher-workflow-panel">
      <div className="teacher-panel-heading">
        <div><h2><GraduationCap size={17} /> AI-assisted teaching workflow</h2><p>Automation handles repetitive work so you can focus on judgment, feedback, and learner outcomes.</p></div>
        <Link to="/assistant" className="teacher-panel-link">Open AI workspace <ArrowUpRight size={13} /></Link>
      </div>
      <div className="teacher-workflow">
        {workflowSteps.map((step, index) => {
          const Icon = step.icon
          return <div className="teacher-workflow-step" key={step.title}>
            <div className="teacher-workflow-icon" style={{ color: step.color, background: `${step.color}16` }}><Icon size={17} /></div>
            <div><strong>{step.title}</strong><span>{step.text}</span></div>
            {index < workflowSteps.length - 1 && <ChevronRight className="teacher-workflow-arrow" size={16} />}
          </div>
        })}
      </div>
    </section>
  </div>
}
