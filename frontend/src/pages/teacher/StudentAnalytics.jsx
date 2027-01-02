import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import api from '../../services/apiService'
import { Activity, BarChart3, BookOpen, CheckCircle2, ClipboardList, Download, RefreshCw, Users } from 'lucide-react'
import toast from 'react-hot-toast'
import { exportCsv } from '../../utils/exportCsv'
import TeacherPerformanceInsights from './TeacherPerformanceInsights'

function percentage(value) { return value == null ? '—' : Number(value).toFixed(1) + '%' }
const COLORS = ['#059669','#2563EB','#7C3AED','#D97706','#F43F5E']
export default function StudentAnalytics() {
  const { user } = useAuth()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [refresh, setRefresh] = useState(0)
  useEffect(() => {
    if (!user?.id) return
    let alive = true
    api.get('/api/teacher/analytics').then(res => {
      if (alive) { setData(res.data); setError(false) }
    }).catch(() => { if (alive) { setData(null); setError(true) } })
      .finally(() => { if (alive) setLoading(false) })
    return () => { alive = false }
  }, [user?.id, refresh])
  const reload = () => { setLoading(true); setRefresh(n=>n+1) }
  const summary = data?.summary
  const recent = data?.recentResults || []
  const exportResults = () => {
    try {
      exportCsv(recent.map(r=>({Student:r.studentName,Subject:r.subjectName||'Standalone exam',Exam:r.examTitle,Score:r.score??'', 'Total Marks':r.totalMarks??'', 'Percentage (%)':r.percentage??'',Status:r.status})), 'skillnex-teacher-recent-'+new Date().toISOString().slice(0,10)+'.csv', 'No recent results to export')
    } catch { toast.error('Could not export recent results') }
  }
  const stats = summary ? [
    {label:'Completed submissions',value:summary.submissions,note:summary.scoredSubmissions+' with recorded marks',icon:ClipboardList,tone:'green'},
    {label:'Average score',value:percentage(summary.averageScorePercent),note:'Scored completed attempts only',icon:BarChart3,tone:'blue'},
    {label:'Pass rate',value:percentage(summary.passRatePercent),note:'40% threshold · scored completions',icon:CheckCircle2,tone:'purple'},
    {label:'Students reached',value:summary.studentsReached,note:'Unique completed learners',icon:Users,tone:'orange'},
  ] : []
  return <div className="teacher-workspace teacher-analytics-page">
    <div className="teacher-workspace-header"><div><div className="teacher-eyebrow"><BarChart3 size={14}/> Teaching workspace / Analytics</div><h1>Student analytics</h1><p>Progress and results for your assigned subjects and assessments only.</p></div><div className="teacher-header-actions"><button className="teacher-outline-btn" onClick={reload} disabled={loading}><RefreshCw size={15}/> Refresh</button><button className="teacher-outline-btn" onClick={exportResults} disabled={!recent.length||loading}><Download size={15}/> Export recent results</button><Link to="/exams" className="teacher-primary-btn"><ClipboardList size={15}/> View exams</Link></div></div>
    {loading && <p role="status">Loading analytics…</p>}
    {!loading && error && <p role="alert">Analytics could not be loaded. Refresh to try again.</p>}
    {!loading && summary && <>
      <div className="teacher-kpi-grid">{stats.map(stat=>{const Icon=stat.icon;return <div className="teacher-kpi" key={stat.label}><div className={'teacher-kpi-icon '+stat.tone}><Icon size={18}/></div><span>{stat.label}</span><strong>{stat.value}</strong><small>{stat.note}</small></div>})}</div>
      <div className="teacher-grid teacher-grid-main">
        <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><BarChart3 size={17}/> Subject performance</h2><p>First 100 assigned subjects · completion is recorded topic coverage, not verified mastery.</p></div></div>
          {data.subjects.length ? <div className="teacher-analytics-subject-list">{data.subjects.map((s,i)=><div className="teacher-analytics-subject" key={s.id}><div className="teacher-analytics-subject-heading"><span className="teacher-analytics-dot" style={{background:COLORS[i%COLORS.length]}}/><strong>{s.name}</strong><small>{s.submissions} completed · {s.students} learners</small><b>{percentage(s.averageScorePercent)}</b></div>{s.averageScorePercent!=null&&<div className="teacher-analytics-bar"><span style={{width:s.averageScorePercent+'%',background:COLORS[i%COLORS.length]}}/></div>}<small className="teacher-analytics-pass">Pass rate {percentage(s.passRatePercent)} · {s.scoredSubmissions} scored completions</small><p>Assigned learners: {s.assignedStudents??'No class assigned'} · Recorded topic completion: {percentage(s.completionPercent)}</p></div>)}</div> : <div className="teacher-empty"><BookOpen size={24}/><span>No subjects assigned yet</span><Link to="/subjects">Open subjects</Link></div>}
        </section>
        <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><ClipboardList size={17}/> Assessment snapshot</h2><p>Recorded outcomes for your own exams.</p></div></div><div className="teacher-analytics-snapshot">{[['Assigned learners',summary.assignedStudents],['Assigned subjects',summary.assignedSubjects],['My exams',summary.examCount],['Open exams',summary.activeExams],['Recorded attempts',summary.attempts],['In progress (recorded)',summary.inProgress],['Terminated',summary.terminated],['Expired',summary.expired]].map(([label,value])=><div key={label}><span>{label}</span><strong>{value}</strong></div>)}</div>{!summary.examCount&&<Link to="/exams/create">Create an exam</Link>}</section>
      </div>
      <TeacherPerformanceInsights insights={data.insights}/>
      <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><Users size={17}/> Recent closed attempts</h2><p>Latest 20 completed, expired or terminated attempts. Older results without immutable scored marks have unknown percentages.</p></div></div>
        {recent.length?<div className="teacher-results-table-wrap"><table className="teacher-results-table"><thead><tr><th>Student</th><th>Subject</th><th>Exam</th><th>Score</th><th>Percentage</th><th>Status</th></tr></thead><tbody>{recent.map(r=><tr key={r.attemptId}><td>{r.studentName||'Learner'}</td><td>{r.subjectName||'Standalone exam'}</td><td>{r.examTitle}</td><td>{r.score==null||r.totalMarks==null?'—':r.score+'/'+r.totalMarks}</td><td>{percentage(r.percentage)}</td><td>{r.status.replaceAll('_',' ')}</td></tr>)}</tbody></table></div>:<p>No closed attempts recorded yet.</p>}
      </section>
      <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><Activity size={17}/> Browser monitoring events</h2><p>Latest reported focus or tab events for your proctored exams. These are not identity checks, webcam surveillance, or proof of misconduct. No real-time surveillance is active.</p></div></div>{data.monitoringEvents.length?<div className="teacher-results-table-wrap"><table className="teacher-results-table"><thead><tr><th>Student</th><th>Exam</th><th>Reported event</th><th>Recorded time</th></tr></thead><tbody>{data.monitoringEvents.map(e=><tr key={e.id}><td>{e.studentName||'Learner'}</td><td>{e.examTitle}</td><td>{e.event}</td><td>{e.loggedAt?new Date(e.loggedAt).toLocaleString():'—'}</td></tr>)}</tbody></table></div>:<p>No browser events recorded for your assessments.</p>}</section>
    </>}
  </div>
}
