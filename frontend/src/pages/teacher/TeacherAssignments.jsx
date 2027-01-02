import { useEffect, useId, useState } from 'react'
import { ClipboardList, Plus, RefreshCw, CheckCircle2 } from 'lucide-react'
import { useAuth } from '../../context/auth-context'
import { getClasses, getSubjects } from '../../services/apiService'
import { listAssignments, createAssignment, editAssignment, publishAssignment, listAssignmentSubmissions, gradeAssignment } from '../../services/assignmentApi'

const emptyForm = { classId: '', subjectId: '', title: '', instructions: '', dueAt: '', maxMarks: '100' }
const formatDate = value => value ? new Date(value).toLocaleString() : 'Not set'
const localDate = value => {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '' : new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}
function safeError(error, fallback) {
  return error?.response?.status === 403 ? 'You no longer have access to this homework or class.'
    : error?.response?.status === 409 ? 'This homework has changed or its deadline has passed. Refresh and try again.'
      : error?.response?.status === 400 ? 'Check the required fields, due date, or marks.' : fallback
}

function GradeCard({ item, assignment, onSaved }) {
  const fieldId = useId()
  const [score, setScore] = useState(item.score == null ? '' : String(item.score))
  const [feedback, setFeedback] = useState(item.feedback || '')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const grade = async event => {
    event.preventDefault()
    setSaving(true); setError('')
    try {
      const { data } = await gradeAssignment(assignment.id, item.id, { score: Number(score), feedback })
      onSaved(data)
    } catch (failure) {
      setError(safeError(failure, 'Could not save feedback. Please try again.'))
    } finally { setSaving(false) }
  }
  return <article className="card" style={{ marginBottom: 12 }}>
    <h3>{item.studentName || 'Student name unavailable'}</h3>
    <p style={{ color: 'var(--text-muted)', margin: '6px 0' }}>Submitted {formatDate(item.submittedAt)} · {item.score == null ? 'Not graded' : item.score + ' / ' + assignment.maxMarks + ' marks'}</p>
    <div style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere', padding: '12px 0' }}>{item.text}</div>
    <form onSubmit={grade} style={{ display: 'grid', gap: 10 }}>
      {error && <p role="alert" style={{ color: 'var(--danger)' }}>{error}</p>}
      <div className="form-group"><label htmlFor={fieldId + "-marks"}>Marks for {item.studentName || 'student'}</label><input id={fieldId + "-marks"} className="form-input" type="number" min="0" max={assignment.maxMarks} value={score} required onChange={e => setScore(e.target.value)} /></div>
      <div className="form-group"><label htmlFor={fieldId + "-feedback"}>Private feedback</label><textarea id={fieldId + "-feedback"} className="form-input" rows={3} maxLength={2000} value={feedback} onChange={e => setFeedback(e.target.value)} /></div>
      <button className="teacher-primary-btn" type="submit" disabled={saving}>{saving ? 'Saving grade…' : item.score == null ? 'Save grade and feedback' : 'Update grade and feedback'}</button>
    </form>
  </article>
}

export default function TeacherAssignments() {
  const { user } = useAuth()
  return user?.id ? <Workspace key={user.id} userId={user.id} /> : <p>Loading teacher account…</p>
}

function Workspace({ userId }) {
  const fieldId = useId()
  const [items, setItems] = useState([])
  const [page, setPage] = useState(0)
  const [more, setMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [listError, setListError] = useState('')
  const [reload, setReload] = useState(0)
  const [classOptions, setClassOptions] = useState([])
  const [subjects, setSubjects] = useState([])
  const [optionsError, setOptionsError] = useState('')
  const [optionsLoading, setOptionsLoading] = useState(true)
  const [form, setForm] = useState(emptyForm)
  const [editing, setEditing] = useState(null)
  const [formOpen, setFormOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')
  const [selected, setSelected] = useState(null)
  const [review, setReview] = useState([])
  const [reviewPage, setReviewPage] = useState(0)
  const [reviewMore, setReviewMore] = useState(false)
  const [reviewLoading, setReviewLoading] = useState(false)
  const [reviewError, setReviewError] = useState('')
  const [reviewReload, setReviewReload] = useState(0)

  useEffect(() => {
    let active = true
    listAssignments(page).then(({ data }) => {
      if (active) { setItems(data.items || []); setMore(Boolean(data.hasMore)); setListError('') }
    }).catch(() => { if (active) { setItems([]); setListError('Could not load homework assignments.'); setMore(false) } })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [page, reload])

  useEffect(() => {
    let active = true
    Promise.all([getClasses(), getSubjects()]).then(([classesResponse, subjectsResponse]) => {
      if (!active) return
      const eligibleClasses = classesResponse.data || []
      const ids = new Set(eligibleClasses.map(cls => String(cls.id)))
      setClassOptions(eligibleClasses)
      setSubjects((subjectsResponse.data || []).filter(subject => String(subject.teacherId) === String(userId) && ids.has(String(subject.classId))))
      setOptionsError('')
    }).catch(() => { if (active) { setClassOptions([]); setSubjects([]); setOptionsError('Could not load assigned classes and subjects.') } })
      .finally(() => { if (active) setOptionsLoading(false) })
    return () => { active = false }
  }, [userId, reload])

  useEffect(() => {
    if (!selected) return
    let active = true
    listAssignmentSubmissions(selected.id, reviewPage).then(({ data }) => {
      if (active) { setReview(data.items || []); setReviewMore(Boolean(data.hasMore)); setReviewError('') }
    }).catch(failure => { if (active) { setReview([]); setReviewError(safeError(failure, 'Could not load submissions.')); setReviewMore(false) } })
      .finally(() => { if (active) setReviewLoading(false) })
    return () => { active = false }
  }, [selected, reviewPage, reviewReload])

  const refresh = () => { setLoading(true); setOptionsLoading(true); setItems([]); setSelected(null); setReview([]); setReload(n => n + 1) }
  const pageTo = next => { setPage(next); setLoading(true); setItems([]); setSelected(null); setReview([]) }
  const reviewPageTo = next => { setReviewPage(next); setReviewLoading(true); setReview([]) }
  const selectReview = item => { setSelected(item); setReviewPage(0); setReview([]); setReviewError(''); setReviewLoading(true); setReviewReload(n => n + 1) }
  const beginCreate = () => { setForm(emptyForm); setEditing(null); setFormOpen(true); setActionError('') }
  const beginEdit = item => {
    setForm({ classId: String(item.classId), subjectId: String(item.subjectId), title: item.title, instructions: item.instructions, dueAt: localDate(item.dueAt), maxMarks: String(item.maxMarks) })
    setEditing(item); setFormOpen(true); setActionError('')
  }
  const submitForm = async event => {
    event.preventDefault()
    setBusy(true); setActionError('')
    try {
      const data = { title: form.title, instructions: form.instructions, dueAt: new Date(form.dueAt).toISOString(), maxMarks: Number(form.maxMarks) }
      if (editing) await editAssignment(editing.id, data)
      else await createAssignment({ ...data, classId: Number(form.classId), subjectId: Number(form.subjectId) })
      setFormOpen(false); setEditing(null); setForm(emptyForm); refresh()
    } catch (failure) { setActionError(safeError(failure, 'Could not save the homework draft.')) }
    finally { setBusy(false) }
  }
  const publish = async item => {
    setBusy(true); setActionError('')
    try {
      const { data } = await publishAssignment(item.id)
      setItems(current => current.map(row => row.id === item.id ? data : row))
    } catch (failure) { setActionError(safeError(failure, 'Could not publish homework.')) }
    finally { setBusy(false) }
  }
  const update = (field, value) => setForm(old => ({ ...old, [field]: value, ...(field === 'classId' ? { subjectId: '' } : {}) }))

  return <div className="teacher-workspace">
    <div className="teacher-workspace-header">
      <div><div className="teacher-eyebrow"><ClipboardList size={14} /> Teaching workspace / Homework</div><h1>Homework assignments</h1><p>Create assignments for your class, publish deadlines and review submitted work manually.</p></div>
      <div className="teacher-header-actions"><button className="teacher-outline-btn" type="button" onClick={refresh} disabled={loading || busy}><RefreshCw size={14} /> Refresh</button><button type="button" className="teacher-primary-btn" onClick={beginCreate} disabled={optionsLoading || !subjects.length || busy}><Plus size={15} /> Create homework</button></div>
    </div>
    {optionsError && <p role="alert">{optionsError}</p>}
    {!optionsLoading && !optionsError && !subjects.length && <div className="teacher-panel">No class-linked subjects assigned. An administrator must assign a class and subject before you can create homework.</div>}
    {actionError && <p role="alert" style={{ color: 'var(--danger)' }}>{actionError}</p>}
    {formOpen && <section className="teacher-panel" style={{ marginBottom: 18 }}>
      <div className="teacher-panel-heading"><h2>{editing ? 'Edit homework draft' : 'New homework draft'}</h2></div>
      <form onSubmit={submitForm} style={{ display: 'grid', gap: 12 }}>
        <div className="form-group"><label htmlFor={fieldId + "-class"}>Class</label><select id={fieldId + "-class"} className="form-input" value={form.classId} required disabled={Boolean(editing)} onChange={e => update('classId', e.target.value)}><option value="">Select class</option>{classOptions.map(cls => <option key={cls.id} value={cls.id}>{cls.name}</option>)}</select></div>
        <div className="form-group"><label htmlFor={fieldId + "-subject"}>Subject</label><select id={fieldId + "-subject"} className="form-input" value={form.subjectId} required disabled={Boolean(editing)} onChange={e => update('subjectId', e.target.value)}><option value="">Select subject</option>{subjects.filter(subject => String(subject.classId) === form.classId).map(subject => <option key={subject.id} value={subject.id}>{subject.name}</option>)}</select></div>
        <div className="form-group"><label htmlFor={fieldId + "-title"}>Title</label><input id={fieldId + "-title"} className="form-input" maxLength={160} required value={form.title} onChange={e => update('title', e.target.value)} /></div>
        <div className="form-group"><label htmlFor={fieldId + "-instructions"}>Instructions</label><textarea id={fieldId + "-instructions"} className="form-input" rows={5} maxLength={8000} required value={form.instructions} onChange={e => update('instructions', e.target.value)} /></div>
        <div className="form-group"><label htmlFor={fieldId + "-due-date"}>Due date and time (local)</label><input id={fieldId + "-due-date"} className="form-input" type="datetime-local" required value={form.dueAt} onChange={e => update('dueAt', e.target.value)} /></div>
        <div className="form-group"><label htmlFor={fieldId + "-max-marks"}>Maximum marks</label><input id={fieldId + "-max-marks"} className="form-input" type="number" min="1" max="1000" required value={form.maxMarks} onChange={e => update('maxMarks', e.target.value)} /></div>
        <div className="teacher-header-actions"><button type="submit" className="teacher-primary-btn" disabled={busy}>{busy ? 'Saving…' : 'Save draft'}</button><button type="button" className="teacher-outline-btn" disabled={busy} onClick={() => { setFormOpen(false); setActionError('') }}>Cancel</button></div>
      </form>
    </section>}
    <section className="teacher-panel">
      <div className="teacher-panel-heading"><h2>Your homework</h2></div>
      {loading ? <p role="status">Loading homework…</p> : listError ? <div role="alert">{listError} <button className="teacher-outline-btn" onClick={refresh}>Retry</button></div> : !items.length ? <div className="teacher-empty"><ClipboardList size={24} /><p>No homework assignments on this page.</p></div> : items.map(item => <article className="card" key={item.id} style={{ marginBottom: 10 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}><h3>{item.title}</h3><span className="teacher-status">{item.status === 'PUBLISHED' ? 'Published' : 'Draft'}</span></div>
        <p>{item.className} · {item.subjectName} · {item.maxMarks} marks</p><p>Due {formatDate(item.dueAt)}</p>
        {item.status === 'DRAFT' ? <div className="teacher-header-actions"><button type="button" className="teacher-outline-btn" onClick={() => beginEdit(item)} disabled={busy}>Edit draft</button><button type="button" className="teacher-primary-btn" disabled={busy} onClick={() => publish(item)}>Publish homework</button></div> :
          <button type="button" className="teacher-outline-btn" onClick={() => selectReview(item)}>Review submissions ({item.submissionCount ?? 0})</button>}
      </article>)}
      <div className="teacher-header-actions"><button type="button" className="teacher-outline-btn" disabled={page === 0 || loading} onClick={() => pageTo(page - 1)}>Previous</button><button type="button" className="teacher-outline-btn" disabled={!more || loading} onClick={() => pageTo(page + 1)}>Next</button></div>
    </section>
    {selected && <section className="teacher-panel" style={{ marginTop: 18 }}>
      <div className="teacher-panel-heading"><div><h2><CheckCircle2 size={16} /> Review: {selected.title}</h2><p>Grades and comments are private to each enrolled learner.</p></div><button type="button" className="teacher-outline-btn" onClick={() => setSelected(null)}>Close review</button></div>
      <p style={{ whiteSpace: 'pre-wrap' }}>{selected.instructions}</p>
      {reviewLoading ? <p role="status">Loading submissions…</p> : reviewError ? <div role="alert">{reviewError} <button className="teacher-outline-btn" onClick={() => { setReviewLoading(true); setReviewReload(n => n + 1) }}>Retry review</button></div> : !review.length ? <div className="teacher-empty">No submissions on this page.</div> : review.map(item => <GradeCard key={item.id + ':' + item.gradedAt} item={item} assignment={selected} onSaved={saved => setReview(current => current.map(row => row.id === saved.id ? saved : row))} />)}
      <div className="teacher-header-actions"><button className="teacher-outline-btn" disabled={!reviewPage || reviewLoading} onClick={() => reviewPageTo(reviewPage - 1)}>Previous submissions</button><button className="teacher-outline-btn" disabled={!reviewMore || reviewLoading} onClick={() => reviewPageTo(reviewPage + 1)}>Next submissions</button></div>
    </section>}
  </div>
}
