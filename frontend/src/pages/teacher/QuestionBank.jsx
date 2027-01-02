import AiPrivacyNotice from '../../components/ui/AiPrivacyNotice'
import { useEffect, useState } from 'react'
import { useAuth } from '../../context/auth-context'
import { getSubjects, getTopics, getPracticeQuestions, practiceQuestions } from '../../services/apiService'
import api from '../../services/apiService'
import { PenSquare, Plus, BookOpen, CheckCircle2, Sparkles, Wand2, ListChecks, Pencil, Save, Trash2 } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import toast from 'react-hot-toast'

export default function QuestionBank() {
  const { user } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [selectedSubject, setSelectedSubject] = useState(null)
  const [questions, setQuestions] = useState([])
  const [topics, setTopics] = useState([])
  const [selectedTopics, setSelectedTopics] = useState([])
  const [suggestions, setSuggestions] = useState('')
  const [generatedQuestions, setGeneratedQuestions] = useState([])
  const [editingQuestion, setEditingQuestion] = useState(null)
  const [prompt, setPrompt] = useState('')
  const [difficulty, setDifficulty] = useState('mixed')
  const [questionCount, setQuestionCount] = useState(5)
  const [suggestionsLoading, setSuggestionsLoading] = useState(false)
  const [loading, setLoading]   = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [editingSavedId, setEditingSavedId] = useState(null)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ questionText: '', optionA: '', optionB: '', optionC: '', optionD: '', correctOption: 'A', marks: 5 })

  useEffect(() => {
    getSubjects()
      .then(r => {
        const subs = (r.data || []).filter(subject => String(subject.teacherId) === String(user?.id))
        setSubjects(subs)
        if (subs.length > 0) setSelectedSubject(subs[0])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user?.id])

  useEffect(() => {
    setSuggestions('')
    setGeneratedQuestions([])
    setSelectedTopics([])
    setQuestions([])
    setShowForm(false)
    setEditingSavedId(null)
    if (!selectedSubject) return
    const loadSaved = async () => {
      try {
        const first = await getPracticeQuestions(selectedSubject.id, { size: 100, page: 0, sort: 'id,desc' })
        const items = [...(first.data || [])]
        for (let page = 1; page < (first.page?.totalPages || 1); page++) {
          const next = await getPracticeQuestions(selectedSubject.id, { size: 100, page, sort: 'id,desc' })
          items.push(...(next.data || []))
        }
        setQuestions(items)
      } catch { toast.error('Could not load saved questions') }
    }
    loadSaved()
    getTopics(selectedSubject.id)
      .then(({ data }) => {
        const nextTopics = data || []
        setTopics(nextTopics)
        if (nextTopics.length > 0) setSelectedTopics([nextTopics[0]])
      })
      .catch(() => setTopics([]))
  }, [selectedSubject])

  const handleGenerateSuggestions = async () => {
    if (!selectedTopics.length || !selectedSubject) return toast.error('Select at least one topic')
    setSuggestionsLoading(true)
    try {
      const { data } = await practiceQuestions({
        topicName: `${selectedSubject.name}: ${selectedTopics.map(topic => topic.title).join(', ')}`,
        gradeLevel: 'general',
        count: questionCount,
        difficulty,
        instructions: prompt,
      })
      const content = data.content || ''
      setSuggestions(content)
      try {
        const json = content.replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/, '').trim()
        const parsed = JSON.parse(json)
        if (!Array.isArray(parsed)) throw new Error('AI response was not a question list')
        setGeneratedQuestions(parsed)
      } catch {
        setGeneratedQuestions([])
        toast.error('AI returned an unreadable format. Please generate again.')
        return
      }
      toast.success('AI suggestions generated')
    } catch (error) {
      toast.error([400, 403].includes(error.response?.status) ? 'Use academic practice-question instructions without personal details or active exam answers.' : 'Could not generate AI questions')
    } finally {
      setSuggestionsLoading(false)
    }
  }

  const resetForm = () => {
    setForm({ questionText: '', optionA: '', optionB: '', optionC: '', optionD: '', correctOption: 'A', marks: 5 })
    setEditingSavedId(null)
    setShowForm(false)
  }

  const handleCreate = async (e) => {
    e.preventDefault()
    if (!selectedSubject || saving) return
    setSaving(true)
    try {
      const body = { ...form, subjectId: selectedSubject.id }
      const { data } = editingSavedId ? await api.put(`/api/questions/${editingSavedId}`, body) : await api.post('/api/questions', body)
      setQuestions(prev => editingSavedId ? prev.map(q => q.id === data.id ? data : q) : [data, ...prev])
      toast.success(editingSavedId ? 'Question updated.' : 'Question created.')
      resetForm()
    } catch {
      toast.error('Question was not saved. Check the selected answer and options.')
    } finally { setSaving(false) }
  }

  const editSaved = question => {
    setEditingSavedId(question.id)
    setForm({ questionText: question.questionText, optionA: question.optionA, optionB: question.optionB,
      optionC: question.optionC || '', optionD: question.optionD || '', correctOption: question.correctOption, marks: question.marks || 1 })
    setShowForm(true)
  }

  const removeSaved = async question => {
    if (saving || !window.confirm('Remove this standalone practice question? Published exams and quizzes are unaffected.')) return
    setSaving(true)
    try {
      await api.delete(`/api/questions/${question.id}`)
      setQuestions(current => current.filter(item => item.id !== question.id))
      if (editingSavedId === question.id) resetForm()
      toast.success('Question removed.')
    } catch { toast.error('Could not remove the practice question.') }
    finally { setSaving(false) }
  }

  const handleSavePracticeQuestions = async () => {
    if (!generatedQuestions.length || !selectedSubject || saving) return
    setSaving(true)
    let savedCount = 0
    try {
      for (const question of generatedQuestions) {
        const { data } = await api.post('/api/questions', {
          questionText: question.questionText, optionA: question.optionA, optionB: question.optionB,
          optionC: question.optionC, optionD: question.optionD, correctOption: question.correctOption,
          subjectId: selectedSubject.id, marks: Number(question.marks) || 1,
        })
        savedCount += 1
        setQuestions(prev => [data, ...prev])
      }
      toast.success(`${savedCount} questions added to the practice bank.`)
      setSuggestions('')
    } catch {
      toast.error(`${savedCount} saved. Remaining questions were not confirmed; review the bank before retrying.`)
    } finally {
      setGeneratedQuestions(current => current.slice(savedCount))
      setEditingQuestion(null)
      setSaving(false)
    }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading…</p></div>

  return (
    <div className="teacher-question-bank page-container">
      <div className="page-header">
        <div>
          <div className="teacher-eyebrow"><PenSquare size={13} /><span>TEACHING / ASSESSMENT</span></div>
          <h1 className="page-title">Question Bank</h1>
          <p className="page-subtitle">Create questions manually or use AI suggestions tailored to a subject topic.</p>
        </div>
        <button className="teacher-primary-btn" onClick={() => showForm ? resetForm() : setShowForm(true)} disabled={!selectedSubject || saving}>
          <Plus size={16} /> {showForm ? 'Cancel' : 'New Question'}
        </button>
      </div>

      {/* Subject selector */}
      <section className="teacher-panel subject-filter-panel">
        <div className="teacher-panel-heading">
          <div>
            <h2><BookOpen size={17} /> Choose subject</h2>
            <p>Switch the curriculum area before selecting a topic.</p>
          </div>
        </div>
        <div className="subject-filter-list">
        {subjects.map(s => (
          <button key={s.id} className={selectedSubject?.id === s.id ? 'teacher-primary-btn' : 'teacher-outline-btn'} onClick={() => setSelectedSubject(s)}>
            <BookOpen size={14} /> {s.name}
          </button>
        ))}
        </div>
      </section>

      {selectedSubject && (
        <section className="teacher-panel ai-question-panel">
          <div className="teacher-panel-heading">
            <div>
              <h2><Sparkles size={17} /> AI suggested questions</h2>
              <p>Generate independent practice questions for students to solve on their own.</p>
            </div>
            <span className="teacher-live"><span /> Study-only AI</span>
          </div>
          <AiPrivacyNotice />
          <div className="ai-question-controls">
            <div className="ai-topic-picker">
              <span>Topics</span>
              <div className="ai-topic-options">
                {topics.map(topic => (
                  <label key={topic.id} className="ai-topic-option">
                    <input type="checkbox" checked={selectedTopics.some(item => item.id === topic.id)}
                      onChange={() => setSelectedTopics(current => current.some(item => item.id === topic.id)
                        ? current.filter(item => item.id !== topic.id)
                        : [...current, topic])} />
                    {topic.title}
                  </label>
                ))}
              </div>
            </div>
            <label>
              <span>Difficulty</span>
              <select value={difficulty} onChange={e => setDifficulty(e.target.value)}>
                <option value="easy">Easy</option>
                <option value="medium">Medium</option>
                <option value="hard">Hard</option>
                <option value="mixed">Mixed</option>
              </select>
            </label>
            <label>
              <span>Questions</span>
              <input type="number" min="1" max="20" value={questionCount} onChange={e => setQuestionCount(Number(e.target.value))} />
            </label>
            <label className="ai-prompt-field">
              <span>Prompt for AI</span>
              <input value={prompt} onChange={e => setPrompt(e.target.value)} placeholder="e.g. Focus on real-life applications…" />
            </label>
            <button className="teacher-primary-btn" onClick={handleGenerateSuggestions} disabled={suggestionsLoading || !selectedTopics.length}>
              <Wand2 size={14} /> {suggestionsLoading ? 'Generating…' : 'Generate suggestions'}
            </button>
          </div>
          {suggestions ? (
            <div className="ai-question-result">
              <div className="ai-question-result-heading"><ListChecks size={15} /> Suggested for {selectedTopics.map(topic => topic.title).join(', ')}</div>
              {generatedQuestions.length > 0 ? (
                <>
                  <div className="ai-generated-question-list">
                    {generatedQuestions.map((question, index) => (
                      <div className="ai-generated-question" key={`${question.questionText}-${index}`}>
                        {editingQuestion === index ? (
                          <div className="ai-question-edit-grid">
                            <textarea value={question.questionText} onChange={e => setGeneratedQuestions(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, questionText: e.target.value } : item))} />
                            {['A', 'B', 'C', 'D'].map(option => <input key={option} value={question[`option${option}`] || ''} placeholder={`Option ${option}`} onChange={e => setGeneratedQuestions(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, [`option${option}`]: e.target.value } : item))} />)}
                            <select value={question.correctOption} onChange={e => setGeneratedQuestions(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, correctOption: e.target.value } : item))}>
                              {['A', 'B', 'C', 'D'].map(option => <option key={option} value={option}>Correct: {option}</option>)}
                            </select>
                            <button type="button" className="teacher-outline-btn" onClick={() => setEditingQuestion(null)}><Save size={13} /> Save edit</button>
                          </div>
                        ) : (
                          <>
                            <strong>{index + 1}. {question.questionText}</strong>
                            <small>Correct answer: {question.correctOption} · {question.marks || 1} marks</small>
                            <button type="button" className="teacher-outline-btn ai-edit-question-btn" onClick={() => setEditingQuestion(index)}><Pencil size={12} /> Edit question</button>
                          </>
                        )}
                      </div>
                    ))}
                  </div>
                  <button className="teacher-primary-btn ai-add-to-exam-btn" disabled={saving} onClick={handleSavePracticeQuestions}>
                    <CheckCircle2 size={14} /> Add to practice bank
                  </button>
                </>
              ) : <div className="ai-question-content">{suggestions.split('\n').map((line, index) => <p key={index}>{line || <br />}</p>)}</div>}
            </div>
          ) : (
            <div className="ai-question-empty"><Sparkles size={22} /><span>Select one or more topics and generate questions for teacher review.</span></div>
          )}
        </section>
      )}

      {/* Create Question Form */}
      {showForm && (
        <div className="teacher-panel create-question-panel">
          <h3 style={{ fontWeight: 700, marginBottom: '16px', fontSize: '16px' }}>{editingSavedId ? 'Edit practice question' : 'Create New Question'}</h3>
          <form onSubmit={handleCreate}>
            <div className="form-group">
              <label>Question Text *</label>
              <textarea className="form-input" rows={3} required value={form.questionText}
                onChange={e => setForm(f => ({ ...f, questionText: e.target.value }))}
                placeholder="Enter the question clearly…" style={{ resize: 'vertical' }}
              />
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
              {['A', 'B', 'C', 'D'].map(opt => (
                <div key={opt} className="form-group">
                  <label>Option {opt} {form.correctOption === opt && <span style={{ color: 'var(--success)', fontSize: '11px' }}>✓ Correct</span>}</label>
                  <input className="form-input" required={opt === 'A' || opt === 'B' || opt === form.correctOption} value={form[`option${opt}`]}
                    onChange={e => setForm(f => ({ ...f, [`option${opt}`]: e.target.value }))}
                    placeholder={`Option ${opt}…`}
                  />
                </div>
              ))}
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
              <div className="form-group">
                <label>Correct Answer</label>
                <select className="form-input" value={form.correctOption} onChange={e => setForm(f => ({ ...f, correctOption: e.target.value }))}>
                  {['A', 'B', 'C', 'D'].map(o => <option key={o} value={o}>Option {o}</option>)}
                </select>
              </div>
              <div className="form-group">
                <label>Marks</label>
                <input type="number" className="form-input" value={form.marks} min={1} max={100}
                  onChange={e => setForm(f => ({ ...f, marks: parseInt(e.target.value) }))} />
              </div>
            </div>
            <button type="submit" className="btn-primary" disabled={saving}><CheckCircle2 size={15} /> {saving ? 'Saving…' : 'Save Question'}</button>
          </form>
        </div>
      )}

      {subjects.length === 0 ? (
        <div className="teacher-panel question-empty-panel"><EmptyState icon={PenSquare} title="No subjects assigned" message="You need assigned subjects to create questions." /></div>
      ) : questions.length === 0 ? (
        <div className="teacher-panel question-empty-panel"><EmptyState icon={PenSquare} title="No questions yet"
          message={`Create your first question for ${selectedSubject?.name || 'this subject'}.`}
          action={<button className="teacher-primary-btn" onClick={() => setShowForm(true)}><Plus size={15} /> Create Question</button>}
        /></div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          {questions.map((q, i) => (
            <div key={q.id || i} className="card">
              <div style={{ fontWeight: 600, fontSize: '14px', marginBottom: '10px' }}>{q.questionText}</div>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '6px', marginBottom: '10px' }}>
                {['A', 'B', 'C', 'D'].map(opt => (
                  <div key={opt} style={{ padding: '6px 10px', borderRadius: 'var(--radius-sm)', fontSize: '13px', background: q.correctOption === opt ? 'rgba(5,150,105,0.12)' : 'var(--bg-section)', color: q.correctOption === opt ? '#059669' : 'var(--text-main)', fontWeight: q.correctOption === opt ? 700 : 400 }}>
                    <strong>{opt}.</strong> {q[`option${opt}`]}
                    {q.correctOption === opt && ' ✓'}
                  </div>
                ))}
              </div>
              <div style={{ fontSize: '12px', color: 'var(--text-subtle)' }}>Marks: {q.marks}</div>
              <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.6rem' }}>
                <button type="button" className="teacher-outline-btn" disabled={saving} onClick={() => editSaved(q)}><Pencil size={13} /> Edit</button>
                <button type="button" className="teacher-outline-btn" disabled={saving} onClick={() => removeSaved(q)}><Trash2 size={13} /> Remove</button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
