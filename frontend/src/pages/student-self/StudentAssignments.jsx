import { useEffect, useId, useState } from 'react'
import { ClipboardList, RefreshCw } from 'lucide-react'
import { useAuth } from '../../context/auth-context'
import { listAssignments, submitAssignment } from '../../services/assignmentApi'

const formatDate = value => value ? new Date(value).toLocaleString() : 'Not set'

function HomeworkCard({ item, onSubmitted }) {
  const responseId = useId()
  const [text, setText] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const late = Date.now() >= new Date(item.dueAt).getTime()
  const submission = item.ownSubmission
  const submit = async event => {
    event.preventDefault(); setSaving(true); setError('')
    try {
      const { data } = await submitAssignment(item.id, text)
      onSubmitted(data)
      setText('')
    } catch (failure) {
      setError(failure?.response?.status === 409 ? 'The deadline may have passed or work was already submitted. Refresh to check.' : failure?.response?.status === 403 ? 'You no longer have access to this homework.' : 'Could not submit your homework. Please try again.')
    } finally { setSaving(false) }
  }
  return <article className="card" style={{ marginBottom: 16 }}>
    <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}><h3>{item.title}</h3><span className="teacher-status">{submission ? submission.score == null ? 'Submitted' : 'Graded' : late ? 'Deadline passed' : 'Open'}</span></div>
    <p>{item.className} · {item.subjectName} · {item.maxMarks} marks</p><p>Due {formatDate(item.dueAt)}</p>
    <p style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere', margin: '16px 0' }}>{item.instructions}</p>
    {submission ? <section>
      <h4>Your submission</h4><p style={{ color: 'var(--text-muted)' }}>Submitted {formatDate(submission.submittedAt)}</p>
      <div style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere', padding: '12px 0' }}>{submission.text}</div>
      {submission.score == null ? <p>Waiting for teacher review.</p> : <><strong>Marks: {submission.score} / {item.maxMarks}</strong><p style={{ whiteSpace: 'pre-wrap' }}>{submission.feedback || 'No additional feedback provided.'}</p></>}
    </section> : late ? <p>Submission deadline passed. New submissions are closed.</p> : <form onSubmit={submit}>
      <div className="form-group"><label htmlFor={responseId}>Your homework response</label><textarea id={responseId} className="form-input" rows={6} maxLength={12000} required value={text} onChange={e => setText(e.target.value)} /></div>
      <p style={{ color: 'var(--text-muted)', fontSize: 12 }}>Text only. Your submitted response is final and can be reviewed by your assigned teacher.</p>
      {error && <p role="alert">{error}</p>}
      <button className="btn-primary" type="submit" disabled={saving || !text.trim()}>{saving ? 'Submitting…' : 'Submit homework'}</button>
    </form>}
  </article>
}

export default function StudentAssignments() {
  const { user } = useAuth()
  return user?.id ? <Workspace key={user.id} /> : <p>Loading learner account…</p>
}

function Workspace() {
  const [page, setPage] = useState(0)
  const [items, setItems] = useState([])
  const [more, setMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    listAssignments(page).then(({ data }) => { if (active) { setItems(data.items || []); setMore(Boolean(data.hasMore)); setError('') } })
      .catch(() => { if (active) { setItems([]); setMore(false); setError('Could not load your homework assignments.') } })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [page, reload])

  const refresh = () => { setItems([]); setLoading(true); setError(''); setReload(n => n + 1) }
  const pageTo = next => { setItems([]); setLoading(true); setPage(next) }

  return <div className="page-container">
    <div className="page-header">
      <div><h1 className="page-title"><ClipboardList size={24} /> Homework</h1><p className="page-subtitle">Complete homework published for your enrolled classes and view private teacher feedback.</p></div>
      <button className="btn-secondary" onClick={refresh} disabled={loading}><RefreshCw size={14} /> Refresh</button>
    </div>
    {loading ? <p role="status">Loading homework…</p> : error ? <div className="card" role="alert">{error} <button className="btn-secondary" onClick={refresh}>Retry</button></div> : !items.length ? <div className="empty-state"><ClipboardList size={40} /><h3>No homework on this page</h3><p>Published homework from your enrolled classes appears here.</p></div> : items.map(item =>
      <HomeworkCard key={item.id} item={item} onSubmitted={submission => setItems(current => current.map(row => row.id === item.id ? { ...row, ownSubmission: submission } : row))} />)}
    <div className="toolbar-controls"><button className="btn-secondary" disabled={page === 0 || loading} onClick={() => pageTo(page - 1)}>Previous</button><button className="btn-secondary" disabled={!more || loading} onClick={() => pageTo(page + 1)}>Next</button></div>
  </div>
}
