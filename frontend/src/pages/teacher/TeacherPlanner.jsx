import { useEffect, useState } from 'react'
import { CalendarDays, Plus, Pencil, Trash2, RefreshCw } from 'lucide-react'
import { useAuth } from '../../context/auth-context'
import api, { getClasses, getSubjects, getTopics } from '../../services/apiService'
import EmptyState from '../../components/ui/EmptyState'
import './teacher-planner.css'

const statuses = { planned: 'Planned', completed: 'Completed', cancelled: 'Cancelled' }
const blankForm = () => {
  const now = new Date()
  const date = [now.getFullYear(), String(now.getMonth() + 1).padStart(2, '0'), String(now.getDate()).padStart(2, '0')].join('-')
  return { plannedDate: date, title: '', notes: '', topicId: '', status: 'planned' }
}

export default function TeacherPlanner() {
  const { user } = useAuth()
  if (!user?.id) return <div className="page-loading" role="status">Loading teacher account…</div>
  return <PlannerWorkspace key={user.id} teacherId={user.id} />
}

function PlannerWorkspace({ teacherId }) {
  const [classes, setClasses] = useState([])
  const [subjects, setSubjects] = useState([])
  const [selectedClass, setSelectedClass] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all([getClasses(), getSubjects()]).then(([classResponse, subjectResponse]) => {
      if (!active) return
      const assigned = classResponse.data || []
      setClasses(assigned)
      setSubjects((subjectResponse.data || []).filter(s => String(s.teacherId) === String(teacherId)))
      setSelectedClass(assigned.length ? String(assigned[0].id) : '')
      setError(false)
    }).catch(() => { if (active) setError(true) }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [teacherId, retry])

  const selected = classes.find(cls => String(cls.id) === selectedClass)
  return <div className="teacher-workspace teacher-planner">
    <header className="teacher-workspace-header">
      <div>
        <div className="teacher-eyebrow"><CalendarDays size={14} /> Teaching workspace / Planner</div>
        <h1>Teaching planner</h1>
        <p>Plan lessons, keep your preparation notes and record completed lessons. Plans are private to the assigned teacher.</p>
      </div>
    </header>
    {loading ? <p role="status">Loading assigned classes…</p> : error
      ? <section className="teacher-panel" role="alert"><p>Could not load assigned classes or subjects.</p>
        <button className="teacher-outline-btn" onClick={() => { setLoading(true); setError(false); setRetry(n => n + 1) }}>Retry</button></section>
      : !classes.length ? <section className="teacher-panel"><EmptyState icon={CalendarDays} title="No assigned classes" message="An administrator must assign a class before you can create teaching plans." /></section>
        : <>
          <section className="teacher-panel planner-class-picker">
            <label htmlFor="planner-class">Assigned class</label>
            <select id="planner-class" className="form-input" value={selectedClass} onChange={e => setSelectedClass(e.target.value)}>
              {classes.map(cls => <option key={cls.id} value={cls.id}>{cls.name}</option>)}
            </select>
          </section>
          {selected && <ClassPlanner key={selectedClass} classId={selected.id} className={selected.name}
            subjects={subjects.filter(s => String(s.classId) === selectedClass)} />}
        </>}
  </div>
}

function ClassPlanner({ classId, className, subjects }) {
  const [topics, setTopics] = useState([])
  const [topicError, setTopicError] = useState(false)
  const [topicsLoading, setTopicsLoading] = useState(true)
  const [plans, setPlans] = useState([])
  const [page, setPage] = useState(0)
  const [pageInfo, setPageInfo] = useState({ totalPages: 0 })
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(blankForm)
  const [showForm, setShowForm] = useState(false)
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)
  const [success, setSuccess] = useState('')

  // Only the selected class's actual subjects determine available topics.
  const subjectKey = subjects.map(s => String(s.id)).join(',')
  useEffect(() => {
    let active = true
    const ids = subjectKey ? subjectKey.split(',') : []
    Promise.all(ids.map(id => getTopics(id).then(r => ({ subjectId: id, topics: r.data || [] }))))
      .then(results => { if (active) { setTopics(results); setTopicError(false) } })
      .catch(() => { if (active) { setTopics([]); setTopicError(true) } })
      .finally(() => { if (active) setTopicsLoading(false) })
    return () => { active = false }
  }, [subjectKey])

  useEffect(() => {
    let active = true
    api.get('/api/teacher/plans', { params: { classId, page, size: 20 } })
      .then(({ data, page: metadata }) => {
        if (active) {
          setPlans(data || [])
          setPageInfo(metadata || { totalPages: (data || []).length ? 1 : 0 })
          setLoadError('')
        }
      }).catch(error => {
        if (active) {
          setPlans([])
          setLoadError(error.response?.status === 403 ? 'Access to this class has changed. Reload your classes.' : 'Could not load plans. Please try again.')
        }
      }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [classId, page, refresh])

  const reload = nextPage => {
    setLoading(true); setLoadError(''); setPlans([])
    setPage(nextPage)
    setRefresh(n => n + 1)
  }
  const start = plan => {
    setEditing(plan?.id || null)
    setForm(plan ? { plannedDate: plan.plannedDate, title: plan.title, notes: plan.notes || '', topicId: plan.topicId == null ? '' : String(plan.topicId), status: plan.status } : blankForm())
    setFormError('')
    setSuccess('')
    setShowForm(true)
  }
  const field = (key, value) => setForm(prev => ({ ...prev, [key]: value }))

  const save = async e => {
    e.preventDefault()
    if (busy) return
    setBusy(true); setSuccess(''); setFormError('')
    try {
      const payload = { ...form, classId, topicId: form.topicId ? Number(form.topicId) : null }
      if (editing) await api.put('/api/teacher/plans/' + editing, payload)
      else await api.post('/api/teacher/plans', payload)
      setSuccess(editing ? 'Plan updated.' : 'Lesson plan added.')
      setShowForm(false); setEditing(null); reload(0)
    } catch (error) {
      setFormError(error.response?.status === 403 ? 'The class or topic is not assigned to you.' : 'The plan was not saved. Check the fields and try again.')
    } finally { setBusy(false) }
  }

  const remove = async plan => {
    if (busy || !window.confirm('Delete this private lesson plan?')) return
    setBusy(true); setSuccess(''); setFormError('')
    try {
      await api.delete('/api/teacher/plans/' + plan.id)
      if (editing === plan.id) { setShowForm(false); setEditing(null) }
      setSuccess('Plan deleted.'); reload(0)
    } catch { setFormError('The plan was not deleted. Refresh and try again.') }
    finally { setBusy(false) }
  }

  const topicName = id => topics.flatMap(group => group.topics).find(topic => String(topic.id) === String(id))?.title
  const hasCurrentTopic = !form.topicId || Boolean(topicName(form.topicId))

  return <>
    <section className="teacher-panel">
      <div className="teacher-panel-heading">
        <div><h2><CalendarDays size={17} /> {className} lesson plans</h2><p>Sorted by lesson date; status is updated manually by you.</p></div>
        <button className="teacher-primary-btn" type="button" disabled={busy || Boolean(loadError)} onClick={() => showForm ? setShowForm(false) : start(null)}>
          <Plus size={15} /> {showForm ? 'Close editor' : 'New lesson plan'}
        </button>
      </div>
      {formError && <p role="alert" className="planner-error">{formError}</p>}
      {success && <p role="status">{success}</p>}
      {showForm && <form className="planner-form" onSubmit={save}>
        <h3>{editing ? 'Edit lesson plan' : 'Add lesson plan'}</h3>
        <div className="planner-fields">
          <label>Lesson date<input className="form-input" type="date" required min="1900-01-01" max="2100-12-31" value={form.plannedDate} onChange={e => field('plannedDate', e.target.value)} /></label>
          <label>Plan status<select className="form-input" value={form.status} onChange={e => field('status', e.target.value)}>{Object.entries(statuses).map(([key, value]) => <option key={key} value={key}>{value}</option>)}</select></label>
          <label>Lesson title<input className="form-input" required maxLength={180} value={form.title} onChange={e => field('title', e.target.value)} /></label>
          <label>Curriculum topic (optional)<select className="form-input" value={form.topicId} onChange={e => field('topicId', e.target.value)} disabled={topicsLoading}>
            <option value="">General lesson (no topic)</option>
            {!hasCurrentTopic && <option value={form.topicId}>Previously linked topic (unavailable)</option>}
            {topics.map(group => <optgroup key={group.subjectId} label={subjects.find(s => String(s.id) === group.subjectId)?.name || 'Subject'}>
              {group.topics.map(topic => <option key={topic.id} value={topic.id}>{topic.title}</option>)}
            </optgroup>)}
          </select></label>
        </div>
        {topicsLoading && <p role="status">Loading curriculum topics…</p>}
        {topicError && <p role="alert">Topics could not be loaded. General lessons are still available.</p>}
        <label>Preparation notes<textarea className="form-input" rows={4} maxLength={4000} value={form.notes} onChange={e => field('notes', e.target.value)} placeholder="Objectives, materials, or teaching activities" /></label>
        <button className="teacher-primary-btn" type="submit" disabled={busy || !hasCurrentTopic || !form.title.trim()}>{busy ? 'Saving…' : 'Save plan'}</button>
      </form>}
      {loading ? <p role="status">Loading lesson plans…</p> : loadError
        ? <div role="alert"><p>{loadError}</p><button className="teacher-outline-btn" onClick={() => reload(page)}><RefreshCw size={14} /> Retry plans</button></div>
        : plans.length === 0 ? <EmptyState icon={CalendarDays} title="No lesson plans" message="Add a date, lesson title and preparation notes to begin." />
          : <div className="planner-list">{plans.map(plan => <article key={plan.id} className="planner-row">
            <div><span className="teacher-status">{statuses[plan.status] || 'Unknown status'}</span>
              <strong>{plan.title}</strong><small>{plan.plannedDate}{plan.topicId != null ? ' · ' + (topicName(plan.topicId) || 'Linked topic unavailable') : ' · General lesson'}</small>
              {plan.notes && <p>{plan.notes}</p>}</div>
            <div className="planner-actions">
              <button className="teacher-outline-btn" type="button" disabled={busy} onClick={() => start(plan)}><Pencil size={14} /> Edit</button>
              <button className="teacher-outline-btn" type="button" disabled={busy} onClick={() => remove(plan)}><Trash2 size={14} /> Delete</button>
            </div>
          </article>)}</div>}
      {!loading && !loadError && pageInfo.totalPages > 1 && <nav className="planner-actions planner-pagination" aria-label="Lesson plan pages">
        <button className="teacher-outline-btn" disabled={page <= 0} onClick={() => reload(page - 1)}>Previous</button>
        <span>Page {page + 1} of {pageInfo.totalPages}</span>
        <button className="teacher-outline-btn" disabled={page + 1 >= pageInfo.totalPages} onClick={() => reload(page + 1)}>Next</button>
      </nav>}
    </section>
  </>
}
