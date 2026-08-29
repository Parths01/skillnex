import { useEffect, useState } from 'react'
import { useAuth } from '../../context/AuthContext'
import { getSubjects } from '../../services/apiService'
import api from '../../services/apiService'
import { PenSquare, Plus, Search, BookOpen, Trash2, CheckCircle2 } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import toast from 'react-hot-toast'

export default function QuestionBank() {
  const { user } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [selectedSubject, setSelectedSubject] = useState(null)
  const [questions, setQuestions] = useState([])
  const [loading, setLoading]   = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({ questionText: '', optionA: '', optionB: '', optionC: '', optionD: '', correctOption: 'A', marks: 5 })

  useEffect(() => {
    getSubjects()
      .then(r => {
        const subs = (r.data || []).filter(s => s.teacherId === user?.id)
        setSubjects(subs)
        if (subs.length > 0) setSelectedSubject(subs[0])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const handleCreate = async (e) => {
    e.preventDefault()
    try {
      const { data } = await api.post('/api/questions', { ...form, subjectId: selectedSubject?.id })
      setQuestions(prev => [data, ...prev])
      setForm({ questionText: '', optionA: '', optionB: '', optionC: '', optionD: '', correctOption: 'A', marks: 5 })
      setShowForm(false)
      toast.success('Question created!')
    } catch {
      toast.error('Failed to create question')
    }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading…</p></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><PenSquare size={24} /> Question Bank</h1>
          <p className="page-subtitle">Create and manage MCQ questions for your subjects.</p>
        </div>
        <button className="btn-primary" onClick={() => setShowForm(s => !s)}>
          <Plus size={16} /> {showForm ? 'Cancel' : 'New Question'}
        </button>
      </div>

      {/* Subject selector */}
      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', flexWrap: 'wrap' }}>
        {subjects.map(s => (
          <button key={s.id} className={selectedSubject?.id === s.id ? 'btn-primary' : 'btn-secondary'} onClick={() => setSelectedSubject(s)}>
            <BookOpen size={14} /> {s.name}
          </button>
        ))}
      </div>

      {/* Create Question Form */}
      {showForm && (
        <div className="card" style={{ marginBottom: '24px' }}>
          <h3 style={{ fontWeight: 700, marginBottom: '16px', fontSize: '16px' }}>Create New Question</h3>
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
                  <input className="form-input" required value={form[`option${opt}`]}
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
            <button type="submit" className="btn-primary"><CheckCircle2 size={15} /> Save Question</button>
          </form>
        </div>
      )}

      {subjects.length === 0 ? (
        <EmptyState icon={PenSquare} title="No subjects assigned" message="You need assigned subjects to create questions." />
      ) : questions.length === 0 ? (
        <EmptyState icon={PenSquare} title="No questions yet"
          message={`Create your first question for ${selectedSubject?.name || 'this subject'}.`}
          action={<button className="btn-primary" onClick={() => setShowForm(true)}><Plus size={15} /> Create Question</button>}
        />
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
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
