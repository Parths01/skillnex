import { useState, useEffect } from 'react'
import { useParams } from 'react-router-dom'
import { getSubject, getTopics, generateNotes, simplifyNotes, expandNotes, summarizeNotes } from '../services/apiService'
import toast from 'react-hot-toast'
import { Brain, Minimize2, Maximize2, AlignLeft, BookOpen, ChevronDown, ChevronUp } from 'lucide-react'

const NOTE_TYPES = [
  { value: 'explanation', label: '📖 Explanation' },
  { value: 'summary',     label: '📋 Summary' },
  { value: 'key_points',  label: '🔑 Key Points' },
  { value: 'examples',    label: '💡 Examples' },
]

export default function SubjectPage() {
  const { id } = useParams()
  const [subject, setSubject] = useState(null)
  const [topics, setTopics] = useState([])
  const [selectedTopic, setSelectedTopic] = useState(null)
  const [noteType, setNoteType] = useState('explanation')
  const [gradeLevel, setGradeLevel] = useState('Class 10')
  const [notes, setNotes] = useState('')
  const [loading, setLoading] = useState(false)
  const [notesLoading, setNotesLoading] = useState(false)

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
              <h2>{selectedTopic.title}</h2>
              <div className="toolbar-controls">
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
                  {notesLoading ? 'Generating…' : 'Generate AI Notes'}
                </button>
              </div>
            </div>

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
                  <h3>Ready to learn?</h3>
                  <p>Select a note type and click <strong>Generate AI Notes</strong> to get started.</p>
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
