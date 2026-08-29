import { useState, useEffect } from 'react'
import { useParams, Link, useNavigate } from 'react-router-dom'
import { getSubject, getTopics, getQuizzes, generateNotes, simplifyNotes, expandNotes, summarizeNotes, markTopicComplete } from '../services/apiService'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'
import {
  Brain, Minimize2, Maximize2, AlignLeft, BookOpen,
  CheckCircle2, Play, Award, Sparkles, HelpCircle, ChevronRight
} from 'lucide-react'

const NOTE_TYPES = [
  { value: 'explanation', label: '📖 Explanation' },
  { value: 'summary',     label: '📋 Summary' },
  { value: 'key_points',  label: '🔑 Key Points' },
  { value: 'examples',    label: '💡 Examples' },
]

export default function SubjectPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()

  const [subject, setSubject] = useState(null)
  const [topics, setTopics] = useState([])
  const [selectedTopic, setSelectedTopic] = useState(null)
  const [quizzes, setQuizzes] = useState([])
  const [noteType, setNoteType] = useState('explanation')
  const [gradeLevel, setGradeLevel] = useState('Class 10')
  const [notes, setNotes] = useState('')
  const [loading, setLoading] = useState(false)
  const [notesLoading, setNotesLoading] = useState(false)
  const [completing, setCompleting] = useState(false)

  useEffect(() => {
    setLoading(true)
    Promise.all([getSubject(id), getTopics(id)])
      .then(([{ data: sub }, { data: tops }]) => {
        setSubject(sub)
        setTopics(tops || [])
        if (tops?.length > 0) setSelectedTopic(tops[0])
      })
      .catch(() => toast.error('Failed to load subject'))
      .finally(() => setLoading(false))
  }, [id])

  useEffect(() => {
    if (!selectedTopic) return
    getQuizzes(selectedTopic.id)
      .then(res => setQuizzes(res.data || []))
      .catch(() => setQuizzes([]))
  }, [selectedTopic])

  const handleGenerate = async () => {
    if (!selectedTopic) return
    setNotesLoading(true)
    setNotes('')
    try {
      const { data } = await generateNotes({
        topicId: selectedTopic.id,
        topicName: selectedTopic.title,
        gradeLevel,
        noteType,
      })
      setNotes(data.content || '')
    } catch {
      toast.error('Failed to generate notes')
    } finally {
      setNotesLoading(false)
    }
  }

  const handleTool = async (tool) => {
    if (!notes.trim()) return toast.error('Generate notes first')
    setNotesLoading(true)
    try {
      const fn = tool === 'simplify' ? simplifyNotes
               : tool === 'expand'   ? expandNotes
               : summarizeNotes
      const { data } = await fn({ content: notes, gradeLevel })
      setNotes(data.content || '')
      toast.success(`Notes ${tool}d!`)
    } catch {
      toast.error(`Failed to ${tool} notes`)
    } finally {
      setNotesLoading(false)
    }
  }

  const handleMarkComplete = async () => {
    if (!selectedTopic || !user?.id) return
    setCompleting(true)
    try {
      await markTopicComplete(selectedTopic.id, { subjectId: subject.id, studentId: user.id })
      toast.success(`'${selectedTopic.title}' marked as completed! 🎉`)
    } catch {
      toast.error('Failed to update progress')
    } finally {
      setCompleting(false)
    }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading…</p></div>
  if (!subject) return <div className="empty-state"><p>Subject not found.</p></div>

  return (
    <div className="topic-page">
      <div className="topic-sidebar">
        <div className="topic-subject-title">
          <BookOpen size={20} />
          <h3>{subject.name}</h3>
        </div>
        <p className="topics-label">Topics</p>
        <div className="topics-list">
          {topics.map(t => (
            <button
              key={t.id}
              className={`topic-btn ${selectedTopic?.id === t.id ? 'active' : ''}`}
              onClick={() => { setSelectedTopic(t); setNotes('') }}
            >
              {t.title}
            </button>
          ))}
          {topics.length === 0 && <p className="no-topics">No topics added yet.</p>}
        </div>
      </div>

      <div className="topic-main">
        {selectedTopic && (
          <>
            <div className="notes-toolbar">
              <div>
                <h2>{selectedTopic.title}</h2>
                <p style={{ color: 'var(--text-muted)', fontSize: '13px', marginTop: '2px' }}>{selectedTopic.description}</p>
              </div>

              <div className="toolbar-controls">
                <button
                  className="btn-secondary"
                  onClick={handleMarkComplete}
                  disabled={completing}
                  title="Mark topic complete"
                >
                  <CheckCircle2 size={16} color="var(--success)" />
                  {completing ? 'Saving…' : 'Mark Done'}
                </button>

                <select value={noteType} onChange={e => setNoteType(e.target.value)}>
                  {NOTE_TYPES.map(n => <option key={n.value} value={n.value}>{n.label}</option>)}
                </select>
                <input
                  type="text"
                  value={gradeLevel}
                  onChange={e => setGradeLevel(e.target.value)}
                  placeholder="Grade level"
                  className="grade-input"
                />
                <button className="btn-primary" onClick={handleGenerate} disabled={notesLoading}>
                  <Brain size={16} />
                  {notesLoading ? 'Generating…' : 'AI Notes'}
                </button>
              </div>
            </div>

            {/* Topic Quizzes Bar */}
            {quizzes.length > 0 && (
              <div className="quiz-banner">
                <Award size={18} color="var(--warning)" />
                <div style={{ flex: 1 }}>
                  <strong style={{ fontSize: '13px', color: 'var(--text-main)' }}>Topic Quiz Available:</strong>
                  <span style={{ fontSize: '13px', color: 'var(--text-muted)', marginLeft: '6px' }}>{quizzes[0].title}</span>
                </div>
                <Link to={`/quizzes/${quizzes[0].id}/take`} className="btn-primary-sm">
                  <Play size={12} /> Take Quiz
                </Link>
              </div>
            )}

            {notes && (
              <div className="notes-action-bar">
                <button onClick={() => handleTool('simplify')} disabled={notesLoading}>
                  <Minimize2 size={14} /> Simplify
                </button>
                <button onClick={() => handleTool('expand')} disabled={notesLoading}>
                  <Maximize2 size={14} /> Expand
                </button>
                <button onClick={() => handleTool('summarize')} disabled={notesLoading}>
                  <AlignLeft size={14} /> Summarize
                </button>
              </div>
            )}

            <div className="notes-content">
              {notesLoading && !notes && (
                <div className="notes-loading">
                  <div className="spinner" />
                  <p>AI is generating your notes…</p>
                </div>
              )}
              {notes && (
                <div className="notes-text">
                  {notes.split('\n').map((line, i) => (
                    <p key={i}>{line || <br />}</p>
                  ))}
                </div>
              )}
              {!notes && !notesLoading && (
                <div className="notes-empty">
                  <Brain size={48} />
                  <h3>Ready to learn {selectedTopic.title}?</h3>
                  <p>Generate instant AI notes or test your understanding with a topic quiz.</p>
                </div>
              )}
            </div>
          </>
        )}
        {!selectedTopic && (
          <div className="notes-empty">
            <BookOpen size={48} />
            <h3>Select a topic from the sidebar</h3>
          </div>
        )}
      </div>
    </div>
  )
}
