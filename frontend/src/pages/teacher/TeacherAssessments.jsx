import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ClipboardList, BookOpen, Lock, Pencil, Plus, RefreshCw } from 'lucide-react'
import api from '../../services/apiService'
import toast from 'react-hot-toast'

function formatDate(value) {
  if (!value) return 'Not scheduled'
  const date = new Date(/Z$|[+-]\d\d:\d\d$/.test(value) ? value : `${value}Z`)
  return Number.isNaN(date.getTime()) ? 'Unknown date' : date.toLocaleString()
}

async function loadPages(path) {
  let res = await api.get(path, { params: { size: 100, page: 0, sort: 'id,desc' } })
  const items = [...(res.data || [])]
  for (let page = 1; page < (res.page?.totalPages || 1); page++) {
    res = await api.get(path, { params: { size: 100, page, sort: 'id,desc' } })
    items.push(...(res.data || []))
  }
  return items
}

export default function TeacherAssessments() {
  const navigate = useNavigate()
  const [data, setData] = useState(null)
  const [error, setError] = useState(false)
  const [pending, setPending] = useState(null)
  const [reload, setReload] = useState(0)
  useEffect(() => {
    let alive = true
    Promise.all([loadPages('/api/exams'), loadPages('/api/quizzes/manage')]).then(([exams, quizzes]) => {
      if (alive) { setData({ exams, quizzes }); setError(false) }
    }).catch(() => { if (alive) setError(true) })
    return () => { alive = false }
  }, [reload])
  const close = async id => {
    if (!window.confirm('Close this exam to new attempts? Existing learners may finish until their own deadline.')) return
    setPending(id)
    try {
      const { data: closed } = await api.post(`/api/exams/${id}/close`)
      if (closed.status !== 'completed') throw new Error('Close not confirmed')
      toast.success('Closed to new attempts.')
      setReload(n => n + 1)
    } catch { toast.error('Could not close the exam.') }
    finally { setPending(null) }
  }
  return <section className="teacher-panel">
    <div className="teacher-panel-heading"><div><h2><ClipboardList size={17} /> Manage assessments</h2><p>Only draft assessments can be edited. Published question sets and answer keys are locked.</p></div><button className="teacher-primary-btn" onClick={() => navigate('/exams/create')}><Plus size={15} /> New assessment</button></div>
    {error ? <div role="alert"><p>Could not load assessment drafts.</p><button className="teacher-outline-btn" onClick={() => { setError(false); setReload(n => n + 1) }}><RefreshCw size={13} /> Retry</button></div>
      : !data ? <p role="status">Loading assessment drafts…</p> : <>
        <h3 style={{ margin: '1rem 0 0.65rem' }}>Timed exams</h3>
        {!data.exams.length && <p>No exams yet. Create and save one privately before publishing.</p>}
        {data.exams.map(exam => <div key={exam.id} className="card" style={{ marginBottom: '0.65rem', display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: '0.7rem' }}>
          <div><strong>{exam.title}</strong><p>{exam.status === 'completed' ? 'Closed' : exam.status === 'draft' ? 'Private draft' : exam.status === 'scheduled' ? 'Scheduled' : 'Published'} · {exam.totalMarks ?? 0} marks · {exam.durationMinutes ?? 30} min</p>{exam.scheduledAt && <small>Opens {formatDate(exam.scheduledAt)}</small>}</div>
          {exam.status === 'draft'
            ? <button className="teacher-outline-btn" onClick={() => navigate('/exams/create', { state: { kind: 'exam', id: exam.id } })}><Pencil size={14} /> Edit / publish</button>
            : ['active', 'scheduled'].includes(exam.status) ? <button className="teacher-outline-btn" disabled={pending !== null} onClick={() => close(exam.id)}><Lock size={14} /> {pending === exam.id ? 'Closing…' : 'Close to new attempts'}</button> : <span><Lock size={14} /> Locked</span>}
        </div>)}
        <h3 style={{ margin: '1rem 0 0.65rem' }}><BookOpen size={16} /> Practice quizzes</h3>
        {!data.quizzes.length && <p>No practice quizzes yet.</p>}
        {data.quizzes.map(quiz => <div key={quiz.id} className="card" style={{ marginBottom: '0.65rem', display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: '0.7rem' }}>
          <div><strong>{quiz.title}</strong><p>{quiz.isActive ? 'Published practice' : 'Private draft'} · {quiz.totalMarks ?? 0} marks</p></div>
          {!quiz.isActive ? <button className="teacher-outline-btn" onClick={() => navigate('/exams/create', { state: { kind: 'quiz', id: quiz.id } })}><Pencil size={14} /> Edit / publish</button> : <span><Lock size={14} /> Locked</span>}
        </div>)}
      </>}
  </section>
}
