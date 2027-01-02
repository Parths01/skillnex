import { useEffect, useState } from 'react'
import { ArrowRight, Compass } from 'lucide-react'
import { Link } from 'react-router-dom'
import api from '../../services/apiService'
import '../../pages/curriculum.css'

const KINDS = { WEAK: 'Review this topic', CONTINUE: 'Continue learning', NEXT: 'Next chapter', REVISE: 'Refresh your learning' }
const COURSE_LABELS = { BCA: 'BCA', BSC_CS: 'BSc Computer Science', MCA: 'MCA', MSC_CS: 'MSc Computer Science' }

export default function CurriculumRecommendations({ grade, subject, stage, course, heading = 'Recommended for you' }) {
  const [state, setState] = useState({ key: null, data: null, error: false })
  const [retry, setRetry] = useState(0)
  const key = JSON.stringify([grade, subject, stage, course, retry])
  useEffect(() => {
    let active = true
    const params = {}
    if (grade) params.grade = Number(grade)
    if (subject) params.subject = subject
    if (stage) params.stage = stage
    if (course) params.course = course
    api.get('/api/curriculum/recommendations', { params })
      .then(({ data }) => {
        if (!Array.isArray(data?.recommendations) || data.recommendations.some(record => typeof record.chapterId !== 'string' || typeof record.title !== 'string' || typeof record.reason !== 'string')) throw new Error('Invalid recommendations')
        if (active) setState({ key, data, error: false })
      }).catch(() => { if (active) setState({ key, data: null, error: true }) })
    return () => { active = false }
  }, [grade, subject, stage, course, key])
  const loading = state.key !== key
  return <section className="curriculum-panel curriculum-recommendations" aria-label={heading}>
    <h2><Compass size={20} aria-hidden="true" /> {heading}</h2>
    {loading ? <p className="curriculum-muted" role="status">Loading recommendations…</p> :
      state.error ? <div role="alert"><p>Recommendations are temporarily unavailable.</p><button type="button" className="btn-outline" onClick={() => setRetry(value => value + 1)}>Retry recommendations</button></div> :
      <>
        {state.data.message && <p className="curriculum-muted">{state.data.message}</p>}
        {state.data.recommendations.length === 0 ? <p>No chapters are recommended yet. Choose your study level, or explore the <Link className="curriculum-back" to="/curriculum">library</Link>.</p> :
          <div className="curriculum-recommendation-grid">{state.data.recommendations.map(record => <Link key={record.chapterId} className="curriculum-card" to={`/curriculum/${encodeURIComponent(record.chapterId)}`}>
            <span className={`curriculum-status ${record.kind === 'WEAK' ? 'needs-review' : ''}`}>{KINDS[record.kind] || 'Suggested chapter'}</span>
            <h3>{record.title}</h3>
            <small>{[record.grade ? `Grade ${record.grade}` : record.courses?.map(course => COURSE_LABELS[course] || course).join(' / ') || (record.stage === 'UNDERGRADUATE' ? 'Undergraduate' : record.stage === 'POSTGRADUATE' ? 'Postgraduate' : null), record.subject].filter(Boolean).join(' · ')}</small>
            <p>{record.reason}</p>
            {Number.isFinite(record.scorePercent) && record.attemptCount > 0 && <small>{Math.round(record.scorePercent)}% self-rated correct · {record.attemptCount} {record.attemptCount === 1 ? 'attempt' : 'attempts'}</small>}
            <span className="curriculum-card-link">Open chapter <ArrowRight size={16} /></span>
          </Link>)}</div>}
      </>}
  </section>
}
