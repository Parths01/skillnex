import AiPrivacyNotice from '../../components/ui/AiPrivacyNotice'
import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import { getSubjects, getTopics, practiceQuestions } from '../../services/apiService'
import api from '../../services/apiService'
import { ClipboardList, CheckCircle2, Shield, Wand2, ListChecks, Pencil, Save } from 'lucide-react'
import toast from 'react-hot-toast'

export default function CreateExam() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading]   = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [topics, setTopics] = useState([])
  const [selectedTopics, setSelectedTopics] = useState([])
  const [generatedQuestions, setGeneratedQuestions] = useState([])
  const [editingQuestion, setEditingQuestion] = useState(null)
  const [prompt, setPrompt] = useState('')
  const [difficulty, setDifficulty] = useState('mixed')
  const [questionCount, setQuestionCount] = useState(5)
  const [generating, setGenerating] = useState(false)
  const [form, setForm] = useState({
    title: '',
    description: '',
    subjectId: '',
    durationMinutes: 60, totalMarks: 100,
    isProctored: true, status: 'active',
    scheduledAt: '',
  })

  useEffect(() => {
    getSubjects()
      .then(r => {
        const ownedSubjects = (r.data || []).filter(s => String(s.teacherId) === String(user?.id))
        // Keep the builder usable for seeded/demo teacher accounts whose subjects
        // were created before teacher ownership was assigned.
        const available = ownedSubjects.length ? ownedSubjects : (r.data || [])
        setSubjects(available)
        if (location.state?.subjectId) {
          setForm(current => ({ ...current, subjectId: String(location.state.subjectId) }))
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [location.state?.subjectId, user?.id])

  useEffect(() => {
    setTopics([])
    setSelectedTopics([])
    if (!form.subjectId) return
    getTopics(form.subjectId).then(({ data }) => setTopics(data || [])).catch(() => setTopics([]))
  }, [form.subjectId])

  const generateExamQuestions = async () => {
    if (!selectedTopics.length || !form.subjectId) return toast.error('Select a subject and at least one topic.')
    const subject = subjects.find(item => String(item.id) === String(form.subjectId))
    setGenerating(true)
    try {
      const { data } = await practiceQuestions({
        topicName: `${subject?.name}: ${selectedTopics.map(topic => topic.title).join(', ')}`,
        gradeLevel: 'Class 10', count: questionCount, difficulty, instructions: prompt,
      })
      const parsed = JSON.parse((data.content || '').replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/, '').trim())
      if (!Array.isArray(parsed)) throw new Error('Invalid question list')
      setGeneratedQuestions(parsed)
      if (!form.title) setForm(current => ({ ...current, title: `AI Exam: ${selectedTopics.map(topic => topic.title).join(', ')}`, description: `AI-generated assessment covering ${selectedTopics.map(topic => topic.title).join(', ')}.` }))
      toast.success('AI exam questions generated')
    } catch (error) {
      toast.error([400, 403].includes(error.response?.status) ? 'Use academic assessment-generation instructions without personal details or live exam answer requests.' : 'Could not generate readable AI questions')
    } finally {
      setGenerating(false)
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!form.subjectId) return toast.error('Please select a subject.')
    setSubmitting(true)
    try {
      const { data: exam } = await api.post('/api/exams', { ...form, createdBy: user?.id, subjectId: parseInt(form.subjectId) })
      await Promise.all(generatedQuestions.map(question => api.post('/api/questions', {
        ...question,
        examId: exam.id,
        marks: Number(question.marks) || 1,
      })))
      toast.success('Exam created successfully!')
      navigate('/exams')
    } catch {
      toast.error('Failed to create exam.')
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /></div>

  return (
    <div className="page-container teacher-create-exam-page">
      <div className="page-header">
        <div>
          <h1 className="page-title"><ClipboardList size={24} /> Create Exam</h1>
          <p className="page-subtitle">Design assessments with optional browser-focus monitoring and AI-assisted question suggestions.</p>
        </div>
      </div>

      <section className="teacher-panel exam-ai-builder">
        <div className="teacher-panel-heading"><div><h2><Wand2 size={17} /> Build exam with AI</h2><p>Select topics, generate questions, review them, then publish the exam.</p></div></div>
        <AiPrivacyNotice />
        <div className="ai-question-controls">
          <div className="ai-topic-picker"><span>Topics</span><div className="ai-topic-options">{topics.map(topic => <label key={topic.id} className="ai-topic-option"><input type="checkbox" checked={selectedTopics.some(item => item.id === topic.id)} onChange={() => setSelectedTopics(current => current.some(item => item.id === topic.id) ? current.filter(item => item.id !== topic.id) : [...current, topic])} />{topic.title}</label>)}</div></div>
          <label><span>Difficulty</span><select value={difficulty} onChange={e => setDifficulty(e.target.value)}><option value="easy">Easy</option><option value="medium">Medium</option><option value="hard">Hard</option><option value="mixed">Mixed</option></select></label>
          <label><span>Questions</span><input type="number" min="1" max="20" value={questionCount} onChange={e => setQuestionCount(Number(e.target.value))} /></label>
          <label className="ai-prompt-field"><span>Prompt for AI</span><input value={prompt} onChange={e => setPrompt(e.target.value)} placeholder="e.g. Include real-life applications…" /></label>
          <button type="button" className="teacher-primary-btn" onClick={generateExamQuestions} disabled={generating || !selectedTopics.length}><Wand2 size={14} /> {generating ? 'Generating…' : 'Generate exam questions'}</button>
        </div>
        {generatedQuestions.length > 0 && <div className="ai-question-result"><div className="ai-question-result-heading"><ListChecks size={15} /> {generatedQuestions.length} questions ready for review</div><p className="form-hint">AI has generated and stored an answer key for each question. Student answers will be checked automatically when they submit.</p>{generatedQuestions.map((question, index) => <div className="ai-generated-question" key={`${question.questionText}-${index}`}>{editingQuestion === index ? <div className="ai-question-edit-grid"><textarea value={question.questionText} onChange={e => setGeneratedQuestions(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, questionText: e.target.value } : item))} />{['A', 'B', 'C', 'D'].map(option => <input key={option} value={question[`option${option}`] || ''} placeholder={`Option ${option}`} onChange={e => setGeneratedQuestions(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, [`option${option}`]: e.target.value } : item))} />)}<select value={question.correctOption} onChange={e => setGeneratedQuestions(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, correctOption: e.target.value } : item))}>{['A', 'B', 'C', 'D'].map(option => <option key={option} value={option}>Correct: {option}</option>)}</select><button type="button" className="teacher-outline-btn" onClick={() => setEditingQuestion(null)}><Save size={13} /> Save edit</button></div> : <><strong>{index + 1}. {question.questionText}</strong><small>A. {question.optionA} · B. {question.optionB} · C. {question.optionC} · D. {question.optionD} · Answer key: {question.correctOption}</small><button type="button" className="teacher-outline-btn ai-edit-question-btn" onClick={() => setEditingQuestion(index)}><Pencil size={12} /> Edit question</button></>}</div>)}</div>}
      </section>

      <div className="teacher-exam-form-wrap">
        <form onSubmit={handleSubmit} className="teacher-panel teacher-exam-form">
          <div className="form-group">
            <label>Exam Title *</label>
            <input className="form-input" required value={form.title} placeholder="e.g. Mathematics Mid-Term Exam"
              onChange={e => setForm(f => ({ ...f, title: e.target.value }))} />
          </div>

          <div className="form-group">
            <label>Description</label>
            <textarea className="form-input" rows={3} value={form.description} style={{ resize: 'vertical' }}
              placeholder="Describe what this exam covers…"
              onChange={e => setForm(f => ({ ...f, description: e.target.value }))} />
          </div>

          <div className="form-group">
            <label>Subject *</label>
            <select className="form-input" required value={form.subjectId}
              onChange={e => setForm(f => ({ ...f, subjectId: e.target.value }))}>
              <option value="">— Select Subject —</option>
              {subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
          </div>

          <div className="teacher-exam-form-grid">
            <div className="form-group">
              <label>Duration (minutes)</label>
              <input type="number" className="form-input" min={5} max={300} value={form.durationMinutes}
                onChange={e => setForm(f => ({ ...f, durationMinutes: parseInt(e.target.value) }))} />
            </div>
            <div className="form-group">
              <label>Total Marks</label>
              <input type="number" className="form-input" min={1} max={1000} value={form.totalMarks}
                onChange={e => setForm(f => ({ ...f, totalMarks: parseInt(e.target.value) }))} />
            </div>
          </div>

          <div className="form-group">
            <label>Schedule Date & Time (optional)</label>
            <input type="datetime-local" className="form-input" value={form.scheduledAt}
              onChange={e => setForm(f => ({ ...f, scheduledAt: e.target.value }))} />
          </div>

          {/* Proctoring toggle */}
          <div className={`teacher-proctor-toggle ${form.isProctored ? 'is-enabled' : ''}`}
            onClick={() => setForm(f => ({ ...f, isProctored: !f.isProctored }))}>
            <Shield size={22} color={form.isProctored ? '#7C3AED' : 'var(--text-muted)'} />
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 700, color: 'var(--text-main)', fontSize: '14px' }}>AI Proctoring</div>
              <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
                {form.isProctored ? 'Enabled — Tab switching, face detection, and fullscreen monitoring active.' : 'Disabled — Standard exam without proctoring.'}
              </div>
            </div>
            <div style={{ width: '44px', height: '24px', borderRadius: '12px', background: form.isProctored ? '#7C3AED' : 'var(--border)', position: 'relative', transition: 'background 0.2s' }}>
              <div style={{ position: 'absolute', width: '18px', height: '18px', borderRadius: '50%', background: '#fff', top: '3px', left: form.isProctored ? '23px' : '3px', transition: 'left 0.2s' }} />
            </div>
          </div>

          <button type="submit" className="btn-primary" disabled={submitting} style={{ width: '100%', justifyContent: 'center' }}>
            <CheckCircle2 size={16} /> {submitting ? 'Creating…' : 'Create Exam'}
          </button>
        </form>
      </div>
    </div>
  )
}
