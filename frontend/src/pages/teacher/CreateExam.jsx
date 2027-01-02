import AiPrivacyNotice from '../../components/ui/AiPrivacyNotice'
import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import { getSubjects, getTopics, practiceQuestions } from '../../services/apiService'
import api from '../../services/apiService'
import { ClipboardList, Shield, Wand2, ListChecks, Plus, Save, Trash2 } from 'lucide-react'
import toast from 'react-hot-toast'

const blank = () => ({ questionText: '', optionA: '', optionB: '', optionC: '', optionD: '', correctOption: 'A', marks: 1 })
const cleanQuestion = q => ({
  questionText: q.questionText || '', optionA: q.optionA || '', optionB: q.optionB || '',
  optionC: q.optionC || '', optionD: q.optionD || '', correctOption: q.correctOption || 'A',
  marks: Number(q.marks ?? 1),
})
const isValid = q => q.questionText.trim() && q.optionA.trim() && q.optionB.trim()
  && ['A', 'B', 'C', 'D'].includes(q.correctOption) && q[`option${q.correctOption}`].trim()
  && Number.isInteger(q.marks) && q.marks >= 1 && q.marks <= 1000

// The API stores scheduled exam dates in UTC. Convert for the teacher's own local-time input.
function localSchedule(utc) {
  if (!utc) return ''
  const value = new Date(/Z$|[+-]\d\d:\d\d$/.test(utc) ? utc : `${utc}Z`)
  if (Number.isNaN(value.getTime())) return ''
  return new Date(value.getTime() - value.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

export default function CreateExam() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const editId = location.state?.id
  const initialKind = location.state?.kind === 'quiz' ? 'quiz' : 'exam'
  const initialSubject = location.state?.subjectId
  const [kind, setKind] = useState(initialKind)
  const [subjects, setSubjects] = useState([])
  const [topics, setTopics] = useState([])
  const [selectedTopics, setSelectedTopics] = useState([])
  const [form, setForm] = useState({ title: '', description: '', subjectId: '', topicId: '', durationMinutes: 60, isProctored: false, scheduledAt: '' })
  const [questions, setQuestions] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [saving, setSaving] = useState(false)
  const [generating, setGenerating] = useState(false)
  const [difficulty, setDifficulty] = useState('mixed')
  const [gradeLevel, setGradeLevel] = useState('general')
  const [count, setCount] = useState(5)
  const [prompt, setPrompt] = useState('')
  const [topicsError, setTopicsError] = useState(false)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      try {
        const { data } = await getSubjects()
        const available = (data || []).filter(subject => String(subject.teacherId) === String(user?.id))
        if (cancelled) return
        setSubjects(available)
        if (!editId) {
          if (available.some(s => String(s.id) === String(initialSubject))) {
            setForm(current => ({ ...current, subjectId: String(initialSubject) }))
          }
          return
        }
        const path = initialKind === 'quiz' ? '/api/quizzes' : '/api/exams'
        const [details, savedQuestions] = await Promise.all([
          api.get(`${path}/${editId}`),
          api.get(`${path}/${editId}/questions`, { params: { size: 100, sort: 'id,asc' } }),
        ])
        const item = details.data
        if ((initialKind === 'exam' && item.status !== 'draft') || (initialKind === 'quiz' && item.isActive)) {
          throw new Error('Published assessments are read-only')
        }
        let subjectId = item.subjectId
        if (initialKind === 'quiz') {
          const topicLists = await Promise.all(available.map(async subject => ({ subject, topics: (await getTopics(subject.id)).data || [] })))
          subjectId = topicLists.find(row => row.topics.some(topic => topic.id === item.topicId))?.subject.id
        }
        if (!available.some(s => String(s.id) === String(subjectId))) throw new Error('You no longer manage the assessment subject')
        if (cancelled) return
        setForm({ title: item.title || '', description: item.description || '', subjectId: String(subjectId), topicId: String(item.topicId || ''), durationMinutes: item.durationMinutes || 30, isProctored: item.isProctored === true, scheduledAt: localSchedule(item.scheduledAt) })
        setQuestions((savedQuestions.data || []).map(cleanQuestion))
      } catch (error) {
        if (!cancelled) setLoadError(error.message || 'Could not load assessment')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    load()
    return () => { cancelled = true }
  }, [editId, initialKind, initialSubject, user?.id])

  useEffect(() => {
    if (!form.subjectId) return
    let cancelled = false
    getTopics(form.subjectId).then(({ data }) => {
      if (!cancelled) { setTopics(data || []); setTopicsError(false) }
    }).catch(() => {
      if (!cancelled) { setTopics([]); setTopicsError(true) }
    })
    return () => { cancelled = true }
  }, [form.subjectId])

  const update = (key, value) => setForm(current => ({ ...current, [key]: value }))
  const changeSubject = value => {
    setTopics([])
    setSelectedTopics([])
    setForm(current => ({ ...current, subjectId: value, topicId: '' }))
  }
  const changeQuestion = (index, key, value) => setQuestions(current =>
    current.map((question, i) => i === index ? { ...question, [key]: value } : question))

  const generate = async () => {
    const chosen = kind === 'quiz' ? topics.filter(t => String(t.id) === form.topicId) : selectedTopics
    if (!chosen.length || !form.subjectId || questions.length + count > 100) return toast.error('Select topics and keep the assessment within 100 questions.')
    const subject = subjects.find(item => String(item.id) === form.subjectId)
    setGenerating(true)
    try {
      const { data } = await practiceQuestions({
        topicName: `${subject?.name}: ${chosen.map(topic => topic.title).join(', ')}`,
        gradeLevel, count, difficulty, instructions: prompt,
      })
      const parsed = JSON.parse((data.content || '').replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/, '').trim())
      if (!Array.isArray(parsed) || !parsed.length || parsed.length > count) throw new Error('Invalid questions')
      const reviewed = parsed.map(cleanQuestion)
      if (!reviewed.every(isValid)) throw new Error('Incomplete AI questions')
      setQuestions(current => [...current, ...reviewed])
      toast.success('Suggestions ready. Verify every question and answer key.')
    } catch (error) {
      toast.error([400, 403].includes(error.response?.status) ? 'Use only academic question-generation instructions.' : 'Could not generate valid questions. Add them manually or try later.')
    } finally { setGenerating(false) }
  }

  const submit = async event => {
    event.preventDefault()
    const publish = event.nativeEvent.submitter?.value === 'publish'
    if (!form.subjectId || (kind === 'quiz' && !form.topicId)) return toast.error('Select an assigned subject and topic as needed.')
    if (questions.length > 100 || !questions.every(isValid)) return toast.error('Review all questions and their selected answers.')
    if (publish && !questions.length) return toast.error('Add at least one question before publishing.')
    setSaving(true)
    try {
      const body = kind === 'quiz'
        ? { topicId: Number(form.topicId), title: form.title, durationMinutes: Number(form.durationMinutes), isActive: publish, questions }
        : { subjectId: Number(form.subjectId), title: form.title, description: form.description,
            durationMinutes: Number(form.durationMinutes), isProctored: form.isProctored,
            scheduledAt: form.scheduledAt ? new Date(form.scheduledAt).toISOString().slice(0, 19) : null,
            publish, questions }
      const path = kind === 'quiz' ? '/api/quizzes' : '/api/exams'
      const { data } = editId ? await api.put(`${path}/${editId}`, body) : await api.post(path, body)
      const published = kind === 'quiz' ? data.isActive : ['active', 'scheduled'].includes(data.status)
      toast.success(published ? 'Assessment published.' : 'Draft saved. It is not visible to students.')
      navigate('/exams')
    } catch (error) {
      toast.error(error.response?.status === 409 ? 'This assessment is no longer editable.' : 'Assessment was not saved. Review the fields and try again.')
    } finally { setSaving(false) }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading assessment…</p></div>
  if (loadError) return <div className="page-container"><div className="teacher-panel" role="alert"><p>{loadError}</p><button className="teacher-outline-btn" onClick={() => navigate('/exams')}>Back to assessments</button></div></div>

  return <div className="page-container teacher-create-exam-page">
    <header className="page-header"><div><h1 className="page-title"><ClipboardList size={24} /> {editId ? 'Edit assessment draft' : 'Create assessment'}</h1>
      <p className="page-subtitle">Build manually or use study-only AI suggestions. Drafts are private; published questions are locked.</p></div></header>
    <form onSubmit={submit} className="teacher-panel teacher-exam-form">
      {!editId && <div className="form-group"><label htmlFor="assessment-kind">Assessment type</label><select id="assessment-kind" className="form-input" value={kind} onChange={e => { setKind(e.target.value); update('topicId', '') }}>
        <option value="exam">Timed exam</option><option value="quiz">Practice quiz (ungraded)</option>
      </select></div>}
      <div className="form-group"><label htmlFor="assessment-title">Title *</label><input id="assessment-title" className="form-input" required maxLength={255} value={form.title} onChange={e => update('title', e.target.value)} /></div>
      <div className="form-group"><label htmlFor="assessment-subject">Assigned subject *</label><select id="assessment-subject" className="form-input" required value={form.subjectId} onChange={e => changeSubject(e.target.value)}>
        <option value="">Select subject</option>{subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
      </select>{!subjects.length && <p role="status">No subjects assigned. Ask your administrator for an assignment.</p>}</div>
      {topicsError && <p role="alert">Could not load topics.</p>}
      {kind === 'quiz' && <div className="form-group"><label htmlFor="assessment-topic">Topic *</label><select id="assessment-topic" className="form-input" required value={form.topicId} onChange={e => update('topicId', e.target.value)}>
        <option value="">Select topic</option>{topics.map(t => <option key={t.id} value={t.id}>{t.title}</option>)}
      </select><p className="form-hint">Practice quizzes can be repeated; their results are not recorded as formal exam marks.</p></div>}
      {kind === 'exam' && <>
        <div className="form-group"><label htmlFor="assessment-description">Description</label><textarea id="assessment-description" className="form-input" rows={3} maxLength={4000} value={form.description} onChange={e => update('description', e.target.value)} /></div>
        <div className="form-group"><label htmlFor="assessment-schedule">Open date and time (optional, your local time)</label><input id="assessment-schedule" type="datetime-local" className="form-input" value={form.scheduledAt} onChange={e => update('scheduledAt', e.target.value)} /></div>
        <label className={`teacher-proctor-toggle ${form.isProctored ? 'is-enabled' : ''}`}><input type="checkbox" checked={form.isProctored} onChange={e => update('isProctored', e.target.checked)} /><Shield size={20} /><span><strong>Browser-focus monitoring</strong><br /><small>Records focus or tab warnings only. No webcam, identity verification or proof of cheating.</small></span></label>
      </>}
      <div className="form-group"><label htmlFor="assessment-duration">{kind === 'exam' ? 'Duration (minutes)' : 'Suggested practice time (minutes)'}</label><input id="assessment-duration" type="number" min={1} max={300} required className="form-input" value={form.durationMinutes} onChange={e => update('durationMinutes', e.target.value)} /></div>
      <section className="exam-ai-builder" style={{ marginTop: '1rem' }}>
        <div className="teacher-panel-heading"><div><h2><Wand2 size={17} /> Optional AI question suggestions</h2><p>AI suggestions are not verified; review answer keys before saving.</p></div></div>
        <AiPrivacyNotice />
        <div className="ai-question-controls">
          {kind === 'exam' && <div className="ai-topic-picker"><span>Topics</span><div className="ai-topic-options">{topics.map(t => <label className="ai-topic-option" key={t.id}><input type="checkbox" checked={selectedTopics.some(item => item.id === t.id)} onChange={() => setSelectedTopics(current => current.some(item => item.id === t.id) ? current.filter(item => item.id !== t.id) : [...current, t])} />{t.title}</label>)}</div></div>}
          <label><span>Study level</span><select value={gradeLevel} onChange={e => setGradeLevel(e.target.value)}><option value="general">General</option><option value="school">School revision</option><option value="undergraduate">Undergraduate</option><option value="postgraduate">Postgraduate</option></select></label>
          <label><span>Difficulty</span><select value={difficulty} onChange={e => setDifficulty(e.target.value)}>{['easy', 'medium', 'hard', 'mixed'].map(d => <option key={d}>{d}</option>)}</select></label>
          <label><span>Questions</span><input type="number" min={1} max={20} value={count} onChange={e => setCount(Number(e.target.value))} /></label>
          <label><span>Instructions</span><input maxLength={2000} value={prompt} onChange={e => setPrompt(e.target.value)} placeholder="e.g. Include conceptual examples" /></label>
          <button type="button" className="teacher-outline-btn" disabled={generating || saving || count < 1 || count > 20 || (kind === 'exam' ? !selectedTopics.length : !form.topicId)} onClick={generate}><Wand2 size={14} /> {generating ? 'Generating…' : 'Generate suggestions'}</button>
        </div>
      </section>
      <div className="teacher-panel-heading" style={{ marginTop: '1rem' }}><div><h2><ListChecks size={17} /> Questions ({questions.length})</h2><p>Total marks: {questions.reduce((sum, q) => sum + (Number(q.marks) || 0), 0)}. Calculated automatically.</p></div>
        <button type="button" className="teacher-outline-btn" disabled={questions.length >= 100 || saving} onClick={() => setQuestions(current => [...current, blank()])}><Plus size={14} /> Add question</button></div>
      {!questions.length && <p role="status">Add questions manually or generate suggestions. An empty draft may be saved but cannot be published.</p>}
      {questions.map((q, index) => <section className="ai-generated-question" key={index} style={{ display: 'block' }}>
        <div className="form-group"><label htmlFor={`q-${index}`}>Question {index + 1}</label><textarea id={`q-${index}`} className="form-input" value={q.questionText} required maxLength={4000} onChange={e => changeQuestion(index, 'questionText', e.target.value)} /></div>
        <div className="teacher-exam-form-grid">{['A', 'B', 'C', 'D'].map(option => <label key={option}>Option {option}<input aria-label={`Question ${index + 1}, option ${option}`} className="form-input" required={option === 'A' || option === 'B' || q.correctOption === option} maxLength={1000} value={q[`option${option}`]} onChange={e => changeQuestion(index, `option${option}`, e.target.value)} /></label>)}</div>
        <div className="teacher-exam-form-grid"><label>Correct option<select aria-label={`Question ${index + 1}, correct option`} className="form-input" value={q.correctOption} onChange={e => changeQuestion(index, 'correctOption', e.target.value)}>{['A', 'B', 'C', 'D'].map(option => <option key={option}>{option}</option>)}</select></label>
          <label>Marks<input aria-label={`Question ${index + 1}, marks`} className="form-input" type="number" required min={1} max={1000} value={q.marks} onChange={e => changeQuestion(index, 'marks', Number(e.target.value))} /></label></div>
        <button type="button" className="teacher-outline-btn" onClick={() => setQuestions(current => current.filter((_, i) => i !== index))}><Trash2 size={14} /> Remove question {index + 1}</button>
      </section>)}
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem', marginTop: '1.2rem' }}>
        <button className="teacher-outline-btn" type="submit" value="draft" disabled={saving || generating || !form.subjectId}><Save size={16} /> {saving ? 'Saving…' : 'Save draft'}</button>
        <button className="teacher-primary-btn" type="submit" value="publish" disabled={saving || generating || !form.subjectId || !questions.length}><ClipboardList size={16} /> Publish {kind === 'exam' ? 'exam' : 'quiz'}</button>
        <button className="teacher-outline-btn" type="button" onClick={() => navigate('/exams')}>Cancel</button>
      </div>
    </form>
  </div>
}
