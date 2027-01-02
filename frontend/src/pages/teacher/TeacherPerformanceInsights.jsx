import { BarChart3, BookOpen, CalendarClock, Users } from 'lucide-react'

const BAND_COLORS=['#9f1239','#b45309','#0d9488','#047857']
const pct=value=>value==null?'—':Number(value).toFixed(1)+'%'
function scheduledDate(value) {
  if (!value) return '—'
  const source=/Z$|[+-]\d\d:\d\d$/.test(value)?value:value+'Z'
  const date=new Date(source)
  return Number.isNaN(date.getTime())?'—':date.toLocaleString()
}
export default function TeacherPerformanceInsights({ insights }) {
  if (!insights) return null
  const scores=insights.scoreDistribution||[]
  const topics=insights.topicCoverageGaps||[]
  const learners=insights.learnerFollowUps||[]
  const scheduled=insights.scheduledExamCoverage||[]
  return <section aria-label="Class performance insights">
    <h2 className="section-heading">Class performance insights</h2>
    <p>Deterministic indicators from your assigned classes and currently enrolled learners. Independent study and self-assessed practice are excluded; these signals are not AI diagnoses or proof of mastery.</p>
    <div className="teacher-grid teacher-grid-main">
      <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><BarChart3 size={17}/> Score distribution</h2><p>Completed class assessments with valid recorded marks only.</p></div></div>
        {insights.scoredClassSubmissions>0?<div className="teacher-analytics-subject-list"><p>{insights.scoredClassSubmissions} scored class submissions</p>{scores.map((band,index)=><div className="teacher-analytics-subject" key={band.label}><div className="teacher-analytics-subject-heading"><span className="teacher-analytics-dot" style={{background:BAND_COLORS[index]}}/><strong>{band.label}</strong><b>{band.count}</b></div><div className="teacher-analytics-bar" aria-hidden="true"><span style={{width:(100*band.count/insights.scoredClassSubmissions)+'%',background:BAND_COLORS[index]}}/></div></div>)}</div>:<p>No scored class submissions are available yet.</p>}
      </section>
      <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><Users size={17}/> Learner follow-up</h2><p>Latest available recorded score below 40%, within a subject. Offer review of completed assessment feedback; avoid labeling ability from limited evidence.</p></div></div>
        {learners.length?<div className="teacher-results-table-wrap"><table className="teacher-results-table"><thead><tr><th>Learner</th><th>Class / Subject</th><th>Latest available score</th><th>Scored attempts</th></tr></thead><tbody>{learners.map((row,i)=><tr key={i}><td>{row.studentName||'Learner'}</td><td>{row.className} / {row.subjectName}</td><td>{pct(row.latestScorePercent)}</td><td>{row.scoredAttempts} · {row.belowThresholdCount} below 40%</td></tr>)}</tbody></table></div>:<p>No learner has a recorded latest score below 40% in these classes, or scored results are not yet available.</p>}
      </section>
    </div>
    <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><BookOpen size={17}/> Topic completion gaps</h2><p>Up to 12 topics with the lowest recorded completion proportion among enrolled learners. Missing completion means no record, not a weak topic. Review coverage or invite learners to complete the topic.</p></div></div>
      {topics.length?<div className="teacher-results-table-wrap"><table className="teacher-results-table"><thead><tr><th>Topic</th><th>Class / Subject</th><th>Recorded completion</th><th>Coverage</th></tr></thead><tbody>{topics.map(t=><tr key={t.topicId}><td>{t.topicTitle}</td><td>{t.className} / {t.subjectName}</td><td>{t.recordedCompletions}/{t.enrolledLearners}</td><td>{pct(t.coveragePercent)}</td></tr>)}</tbody></table></div>:<p>No incomplete topic records are available for your current enrollments.</p>}
    </section>
    <section className="teacher-panel"><div className="teacher-panel-heading"><div><h2><CalendarClock size={17}/> Scheduled assessment follow-up</h2><p>Scheduled opening time has passed; no completion recorded for some enrolled learners. An opening time is not a submission due date.</p></div></div>
      <p><strong>{insights.elapsedInProgressDeadlines||0}</strong> class attempts still recorded in progress whose stored attempt deadline has elapsed. These may await final status reconciliation.</p>
      {scheduled.length?<div className="teacher-results-table-wrap"><table className="teacher-results-table"><thead><tr><th>Assessment</th><th>Class / Subject</th><th>Scheduled opening</th><th>Completed learners</th><th>No attempt recorded</th></tr></thead><tbody>{scheduled.map(exam=><tr key={exam.examId}><td>{exam.examTitle} · {exam.status}</td><td>{exam.className} / {exam.subjectName}</td><td>{scheduledDate(exam.scheduledAt)}</td><td>{exam.learnersWithCompletion}/{exam.enrolledLearners}</td><td>{exam.enrolledLearners-exam.learnersWithAttempt}</td></tr>)}</tbody></table></div>:<p>No incomplete scheduled class assessments match this check.</p>}
    </section>
  </section>
}
