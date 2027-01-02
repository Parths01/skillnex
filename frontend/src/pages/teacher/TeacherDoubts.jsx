import AiPrivacyNotice from '../../components/ui/AiPrivacyNotice'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import { getSubjects } from '../../services/apiService'
import {
  HelpCircle, CheckCircle2, Clock, MessageSquare,
  ChevronRight, Filter, Search, Send, Sparkles
} from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import toast from 'react-hot-toast'
import api from '../../services/apiService'

export default function TeacherDoubts() {
  const { user } = useAuth()
  const [doubts, setDoubts]         = useState([])
  const [filter, setFilter]         = useState('all') // all | open | answered
  const [search, setSearch]         = useState('')
  const [selected, setSelected]     = useState(null)
  const [answer, setAnswer]         = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [solvingWithAI, setSolvingWithAI] = useState(false)
  const [loading, setLoading]       = useState(true)

  // Teachers see all doubts from all students for their subjects
  useEffect(() => {
    Promise.all([api.get('/api/doubts'), getSubjects()])
      .then(([doubtsResponse, subjectsResponse]) => {
        const subjectIds = new Set(
          (subjectsResponse.data || [])
            .filter(subject => subject.teacherId === user?.id)
            .map(subject => subject.id)
        )
        setDoubts((doubtsResponse.data || []).filter(doubt => subjectIds.has(doubt.subjectId)))
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user?.id])

  const filtered = doubts.filter(d => {
    const matchFilter = filter === 'all' || d.status === filter
    const matchSearch = !search || d.question?.toLowerCase().includes(search.toLowerCase())
    return matchFilter && matchSearch
  })

  const handleAnswer = async () => {
    if (!answer.trim() || !selected) return
    setSubmitting(true)
    try {
      await api.put(`/api/doubts/${selected.id}/answer`, { teacherAnswer: answer, teacherId: user?.id })
      setDoubts(prev => prev.map(d => d.id === selected.id ? { ...d, teacherAnswer: answer, status: 'answered' } : d))
      setSelected(prev => ({ ...prev, teacherAnswer: answer, status: 'answered' }))
      setAnswer('')
      toast.success('Answer submitted!')
    } catch {
      toast.error('Failed to submit answer.')
    } finally {
      setSubmitting(false)
    }
  }

  const handleSolveWithAI = async () => {
    if (!selected) return
    setSolvingWithAI(true)
    try {
      const { data } = await api.put(`/api/doubts/${selected.id}/ai-solve`)
      setDoubts(prev => prev.map(d => d.id === selected.id ? data : d))
      setSelected(data)
      toast.success('AI answer generated for your review.')
    } catch {
      toast.error('Could not generate an AI answer.')
    } finally {
      setSolvingWithAI(false)
    }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading doubts…</p></div>

  const open     = doubts.filter(d => d.status !== 'answered').length
  const answered = doubts.filter(d => d.status === 'answered').length

  return (
    <div className="page-container teacher-doubts-page">
      <div className="page-header">
        <div>
          <h1 className="page-title"><HelpCircle size={24} /> Student Doubts</h1>
          <p className="page-subtitle">Review AI-assisted suggestions, then add the human context each learner needs.</p>
        </div>
        <div style={{ display: 'flex', gap: '10px' }}>
          <div className="stats-chip"><Clock size={14} /><span>{open} Pending</span></div>
          <div className="stats-chip" style={{ background: 'rgba(5,150,105,0.12)', color: '#059669' }}>
            <CheckCircle2 size={14} /><span>{answered} Answered</span>
          </div>
        </div>
      </div>

      {/* Filter + Search */}
      <div className="teacher-panel teacher-doubts-toolbar">
        {['all', 'open', 'answered'].map(f => (
          <button key={f} className={filter === f ? 'btn-primary' : 'btn-secondary'} style={{ padding: '6px 16px', fontSize: '13px' }} onClick={() => setFilter(f)}>
            {f.charAt(0).toUpperCase() + f.slice(1)}
          </button>
        ))}
        <div style={{ flex: 1, position: 'relative', minWidth: '200px' }}>
          <Search size={15} style={{ position: 'absolute', left: '10px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-subtle)' }} />
          <input
            className="form-input" placeholder="Search doubts…" value={search}
            onChange={e => setSearch(e.target.value)}
            style={{ paddingLeft: '34px', height: '38px', fontSize: '13px' }}
          />
        </div>
      </div>

      <div className={`teacher-doubts-layout ${selected ? 'has-selection' : ''}`}>
        {/* Doubts List */}
        <div className="teacher-panel teacher-doubts-list">
          {filtered.length === 0 ? (
            <EmptyState icon={HelpCircle} title={filter === 'open' ? 'No pending doubts!' : 'No doubts found'} message="All student questions will appear here." />
          ) : (
            <div className="teacher-doubt-cards">
              {filtered.map(d => (
                <div
                  key={d.id}
                  className={`card doubt-card ${selected?.id === d.id ? 'doubt-card-active' : ''}`}
                  onClick={() => { setSelected(d); setAnswer('') }}
                  style={{ cursor: 'pointer' }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '6px' }}>
                    <span style={{ fontSize: '11px', fontWeight: 700, color: 'var(--primary)', background: 'var(--primary-subtle)', padding: '2px 8px', borderRadius: '99px' }}>
                      {d.subjectName || 'General'}
                    </span>
                    <span className={`status-badge ${d.status === 'answered' ? 'success' : 'warning'}`}>
                      {d.status === 'answered' ? '✓ Answered' : 'Pending'}
                    </span>
                  </div>
                  <p style={{ fontSize: '14px', fontWeight: 600, color: 'var(--text-main)', marginBottom: '4px' }}>
                    {d.question?.substring(0, 100)}{d.question?.length > 100 ? '…' : ''}
                  </p>
                  <div style={{ fontSize: '11px', color: 'var(--text-subtle)' }}>
                    Student #{d.studentId} · {d.createdAt ? new Date(d.createdAt).toLocaleDateString() : '—'}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Detail & Answer Panel */}
        {selected && (
          <div className="teacher-panel teacher-doubt-detail">
            <div className="teacher-doubt-question">
              <div style={{ fontSize: '12px', fontWeight: 700, color: 'var(--primary)', marginBottom: '6px' }}>
                {selected.subjectName || 'General'} — Student Doubt
              </div>
              <p style={{ fontSize: '14px', fontWeight: 600, color: 'var(--text-main)', marginBottom: '8px' }}>{selected.question}</p>
            </div>

            {selected.aiAnswer && (
              <div className="teacher-doubt-ai-answer">
                <div style={{ fontSize: '11px', fontWeight: 700, color: '#059669', marginBottom: '6px' }}>AI Answer</div>
                <p style={{ fontSize: '13px', color: 'var(--text-main)', whiteSpace: 'pre-line' }}>{selected.aiAnswer}</p>
              </div>
            )}

            <AiPrivacyNotice />
            <button className="teacher-outline-btn teacher-doubt-ai-btn" onClick={handleSolveWithAI} disabled={solvingWithAI}>
              <Sparkles size={15} /> {solvingWithAI ? 'Solving with AI…' : selected.aiAnswer ? 'Regenerate AI answer' : 'Solve with AI'}
            </button>

            {selected.teacherAnswer ? (
              <div className="teacher-doubt-teacher-answer">
                <div style={{ fontSize: '11px', fontWeight: 700, color: '#0891B2', marginBottom: '6px' }}>Your Answer</div>
                <p style={{ fontSize: '13px', color: 'var(--text-main)' }}>{selected.teacherAnswer}</p>
              </div>
            ) : (
              <div>
                <label style={{ fontSize: '13px', fontWeight: 600, color: 'var(--text-main)', display: 'block', marginBottom: '8px' }}>
                  Add Your Expert Answer
                </label>
                <textarea
                  className="form-input" rows={5} value={answer}
                  onChange={e => setAnswer(e.target.value)}
                  placeholder="Write a clear, helpful answer for the student…"
                  style={{ resize: 'vertical', marginBottom: '12px' }}
                />
                <button className="btn-primary" onClick={handleAnswer} disabled={submitting || !answer.trim()}>
                  <Send size={15} /> {submitting ? 'Submitting…' : 'Submit Answer'}
                </button>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  )
}
