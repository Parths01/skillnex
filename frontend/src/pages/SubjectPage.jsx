import AiPrivacyNotice from '../components/ui/AiPrivacyNotice'
import { useState, useEffect } from 'react'
import { useParams, useSearchParams, Link } from 'react-router-dom'
import api, { getSubject, getTopics, getQuizzes, getPracticeQuestions, generateNotes, simplifyNotes, expandNotes, summarizeNotes, markTopicComplete, getProgressOverview, getSubjectMaterials, getSubjectMaterialContent, uploadSubjectMaterial } from '../services/apiService'
import { useAuth } from '../context/auth-context'
import toast from 'react-hot-toast'
import {
  Brain, Minimize2, Maximize2, AlignLeft, BookOpen,
  CheckCircle2, Play, Award, Sparkles, FileText, Eye, X
} from 'lucide-react'

const NOTE_TYPES = [
  { value: 'explanation', label: '📖 Explanation' },
  { value: 'summary',     label: '📋 Summary' },
  { value: 'key_points',  label: '🔑 Key Points' },
  { value: 'examples',    label: '💡 Examples' },
]

export default function SubjectPage() {
  const { id } = useParams()
  const [searchParams] = useSearchParams()
  const requestedTopicId = searchParams.get('topic')
  const { user } = useAuth()
  const role = user?.role?.toLowerCase()
  const isTeacher = role === 'teacher'
  const isAdmin = role === 'admin'
  const isStudent = role === 'student'

  const [subject, setSubject] = useState(null)
  const [topics, setTopics] = useState([])
  const [completedTopicIds, setCompletedTopicIds] = useState([])
  const canManage = isAdmin || (isTeacher && subject?.teacherId != null && String(subject.teacherId) === String(user?.id))
  const [newTopic, setNewTopic] = useState({ title: '', description: '' })
  const [creatingTopic, setCreatingTopic] = useState(false)
  const [selectedTopic, setSelectedTopic] = useState(null)
  const [quizzes, setQuizzes] = useState([])
  const [practiceQuestions, setPracticeQuestions] = useState([])
  const [noteType, setNoteType] = useState('explanation')
  const [gradeLevel, setGradeLevel] = useState('')
  const [notes, setNotes] = useState('')
  const [loading, setLoading] = useState(false)
  const [notesLoading, setNotesLoading] = useState(false)
  const [completing, setCompleting] = useState(false)
  const [materials, setMaterials] = useState([])
  const [materialTitle, setMaterialTitle] = useState('')
  const [materialFile, setMaterialFile] = useState(null)
  const [uploadingMaterial, setUploadingMaterial] = useState(false)
  const [viewingMaterial, setViewingMaterial] = useState(null)
  const [materialContent, setMaterialContent] = useState('')
  const [materialLoading, setMaterialLoading] = useState(false)

  useEffect(() => {
    setLoading(true)
    Promise.all([getSubject(id), getTopics(id), getSubjectMaterials(id), getPracticeQuestions(id)])
      .then(([{ data: sub }, { data: tops }, { data: docs }, { data: practice }]) => {
        setSubject(sub)
        setTopics(tops || [])
        setMaterials(docs || [])
        setPracticeQuestions(practice || [])
        setSelectedTopic(tops?.find(topic => String(topic.id) === requestedTopicId) || tops?.[0] || null)
        setNotes('')
      })
      .catch(() => toast.error('Failed to load subject'))
      .finally(() => setLoading(false))
  }, [id, requestedTopicId])

  useEffect(() => {
    if (!isStudent || !user?.id) return
    let active = true
    getProgressOverview(user.id).then(({ data }) => {
      if (active) setCompletedTopicIds(data.completedTopicIds || [])
    }).catch(() => {})
    return () => { active = false }
  }, [isStudent, user?.id])

  const handleCreateTopic = async event => {
    event.preventDefault()
    if (!newTopic.title.trim()) return toast.error('Enter a topic title')
    setCreatingTopic(true)
    try {
      const orderIndex = Math.max(-1, ...topics.map(topic => topic.orderIndex ?? 0)) + 1
      const { data } = await api.post(`/api/subjects/${id}/topics`, { title: newTopic.title.trim(), description: newTopic.description.trim() || null, orderIndex })
      setTopics(current => [...current, data])
      setSelectedTopic(data)
      setNotes('')
      setNewTopic({ title: '', description: '' })
      toast.success('Topic created')
    } catch (error) {
      toast.error(error.response?.data?.message || 'Could not create topic')
    } finally {
      setCreatingTopic(false)
    }
  }

  const handleMaterialUpload = async (event) => {
    event.preventDefault()
    if (!materialFile || !materialTitle.trim()) return toast.error('Add a title and PDF file')
    setUploadingMaterial(true)
    try {
      const form = new FormData()
      form.append('title', materialTitle.trim())
      form.append('file', materialFile)
      if (selectedTopic?.id) form.append('topicId', selectedTopic.id)
      const { data } = await uploadSubjectMaterial(id, form)
      setMaterials(current => [data, ...current])
      setMaterialTitle('')
      setMaterialFile(null)
      event.target.reset()
      toast.success('PDF processed and added to the AI knowledge base')
    } catch (error) {
      toast.error(error.response?.status === 400 ? 'Only readable PDF files are supported' : 'Could not upload PDF')
    } finally {
      setUploadingMaterial(false)
    }
  }

  useEffect(() => {
    if (!isStudent) return
    if (!selectedTopic) return
    getQuizzes(selectedTopic.id)
      .then(res => setQuizzes(res.data || []))
      .catch(() => setQuizzes([]))
  }, [isStudent, selectedTopic])

  const handleViewMaterial = async (material) => {
    if (viewingMaterial?.id === material.id) {
      setViewingMaterial(null)
      return
    }
    setMaterialLoading(true)
    try {
      const { data } = await getSubjectMaterialContent(id, material.id)
      setViewingMaterial(material)
      setMaterialContent(data)
    } catch {
      toast.error('Could not load this study material')
    } finally {
      setMaterialLoading(false)
    }
  }

  const handleGenerate = async () => {
    if (!selectedTopic) return
    setNotesLoading(true)
    setNotes('')
    try {
      const { data } = await generateNotes({
        topicId: selectedTopic.id,
        topicName: selectedTopic.title,
        ...(gradeLevel.trim() ? { gradeLevel: gradeLevel.trim() } : {}),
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
      const { data } = await fn({ content: notes, ...(gradeLevel.trim() ? { gradeLevel: gradeLevel.trim() } : {}) })
      setNotes(data.content || '')
      toast.success(`Notes ${tool}d!`)
    } catch {
      toast.error(`Failed to ${tool} notes`)
    } finally {
      setNotesLoading(false)
    }
  }

  const handleMarkComplete = async () => {
    if (!selectedTopic || !user?.id || completedTopicIds.includes(selectedTopic.id)) return
    setCompleting(true)
    try {
      await markTopicComplete(selectedTopic.id, { subjectId: subject.id, studentId: user.id })
      setCompletedTopicIds(current => [...new Set([...current, selectedTopic.id])])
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
    <div className={`topic-page ${canManage ? 'teacher-subject-page' : ''}`}>
      {canManage && (
        <>
        <header className="teacher-subject-header">
          <div>
            <div className="teacher-eyebrow"><BookOpen size={13} /><span>TEACHING / SUBJECTS</span></div>
            <h1>{subject.name}</h1>
            <p>Manage study material and prepare AI-assisted learning content for this subject.</p>
          </div>
          <span className="teacher-live"><span /> Subject workspace</span>
        </header>
        <section className="teacher-panel" style={{ gridColumn: '1 / -1' }}>
          <div className="teacher-panel-heading"><div><h2><BookOpen size={17} /> Add a topic</h2><p>Create a new topic in {subject.name}.</p></div></div>
          <form className="teacher-knowledge-form" onSubmit={handleCreateTopic} style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 180px), 1fr))' }}>
            <label><span>Topic title</span><input required maxLength={255} value={newTopic.title} onChange={event => setNewTopic(previous => ({ ...previous, title: event.target.value }))} placeholder="e.g. Introduction to arrays" /></label>
            <label><span>Description</span><input maxLength={4000} value={newTopic.description} onChange={event => setNewTopic(previous => ({ ...previous, description: event.target.value }))} placeholder="Learning objectives" /></label>
            <button className="btn-primary" disabled={creatingTopic}>{creatingTopic ? 'Creating…' : 'Create topic'}</button>
          </form>
        </section>
        {isTeacher && <section className="teacher-knowledge-card">
          <div className="teacher-knowledge-copy">
            <div className="teacher-knowledge-icon"><Sparkles size={18} /></div>
            <div>
              <span className="eyebrow">AI KNOWLEDGE BASE</span>
              <h3>Add teacher knowledge</h3>
              <p>Upload a PDF for this subject or the selected topic. Students will get answers grounded in this material.</p>
            </div>
          </div>
          <AiPrivacyNotice />
          <form className="teacher-knowledge-form" onSubmit={handleMaterialUpload}>
            <label>
              <span>Material title</span>
              <input value={materialTitle} onChange={e => setMaterialTitle(e.target.value)} placeholder="e.g. Chapter 1 notes" />
            </label>
            <label>
              <span>PDF file</span>
              <input type="file" accept="application/pdf,.pdf" onChange={e => setMaterialFile(e.target.files?.[0] || null)} />
            </label>
            <button className="btn-primary" disabled={uploadingMaterial}>{uploadingMaterial ? 'Processing…' : 'Upload PDF'}</button>
          </form>
          <div className="teacher-knowledge-footer">
            <span>PDF only · Text is extracted securely for AI answers</span>
            {materials.length > 0 && <strong>{materials.length} PDF{materials.length > 1 ? 's' : ''} available</strong>}
          </div>
        </section>}
        </>
      )}
      {canManage && (
        <section className="teacher-panel teacher-materials-panel">
          <div className="teacher-panel-heading">
            <div>
              <h2><FileText size={17} /> Study materials</h2>
              <p>Review the PDFs uploaded for {subject.name}. These materials are available to Skillnex AI.</p>
            </div>
            <span className="teacher-status">{materials.length} indexed</span>
          </div>
          {materials.length === 0 ? (
            <div className="teacher-empty teacher-materials-empty">
              <FileText size={24} />
              <span>No study materials uploaded yet</span>
              <small>{isTeacher ? "Upload a PDF above to build this subject's AI knowledge base." : 'The assigned teacher can upload PDFs for this subject.'}</small>
            </div>
          ) : (
            <div className="teacher-material-list">
              {materials.map(material => (
                <div className="teacher-material-row" key={material.id}>
                  <span className="teacher-material-icon"><FileText size={16} /></span>
                  <div>
                    <strong>{material.title}</strong>
                    <small>{material.fileName}{material.topicId ? ' · linked to selected topic' : ' · subject-wide material'}</small>
                  </div>
                  <button className="teacher-material-view" onClick={() => handleViewMaterial(material)} disabled={materialLoading}>
                    <Eye size={14} /> {viewingMaterial?.id === material.id ? 'Hide' : 'View'}
                  </button>
                </div>
              ))}
            </div>
          )}
          {viewingMaterial && (
            <div className="teacher-material-preview">
              <div className="teacher-material-preview-heading">
                <strong>{viewingMaterial.title}</strong>
                <button onClick={() => setViewingMaterial(null)} aria-label="Close preview"><X size={15} /></button>
              </div>
              <pre>{materialContent}</pre>
            </div>
          )}
        </section>
      )}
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
              {t.title} {isStudent && completedTopicIds.includes(t.id) && <CheckCircle2 size={14} color="var(--success)" aria-label="Completed" />}
            </button>
          ))}
          {topics.length === 0 && <p className="no-topics">No topics added yet.</p>}
        </div>
      </div>

      <div className="topic-main">
        {selectedTopic && (
          <>
            <AiPrivacyNotice />
            <div className="notes-toolbar">
              <div>
                <h2>{selectedTopic.title}</h2>
                <p style={{ color: 'var(--text-muted)', fontSize: '13px', marginTop: '2px' }}>{selectedTopic.description}</p>
              </div>

              <div className="toolbar-controls">
                {isStudent && (
                  <button
                    className="btn-secondary"
                    onClick={handleMarkComplete}
                    disabled={completing || completedTopicIds.includes(selectedTopic.id)}
                    title="Mark topic complete"
                  >
                    <CheckCircle2 size={16} color="var(--success)" />
                    {completing ? 'Saving…' : completedTopicIds.includes(selectedTopic.id) ? 'Completed' : 'Mark Done'}
                  </button>
                )}

                <select value={noteType} onChange={e => setNoteType(e.target.value)}>
                  {NOTE_TYPES.map(n => <option key={n.value} value={n.value}>{n.label}</option>)}
                </select>
                <input
                  type="text"
                  value={gradeLevel}
                  onChange={e => setGradeLevel(e.target.value)}
                  aria-label="Optional study level override"
                  placeholder={isStudent ? "Use my education profile" : "Optional study level"}
                  maxLength={120}
                  className="grade-input"
                />
                <button className="btn-primary" onClick={handleGenerate} disabled={notesLoading}>
                  <Brain size={16} />
                  {notesLoading ? 'Generating…' : 'AI Notes'}
                </button>
              </div>
            </div>

            {/* Topic Quizzes Bar */}
            {quizzes.length > 0 && isStudent && (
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

            {practiceQuestions.length > 0 && isStudent && (
              <div className="quiz-banner practice-question-banner">
                <FileText size={18} color="var(--primary)" />
                <div style={{ flex: 1 }}>
                  <strong style={{ display: 'block', fontSize: '13px', color: 'var(--text-main)' }}>Practice questions</strong>
                  <span style={{ fontSize: '12px', color: 'var(--text-muted)' }}>{practiceQuestions.length} questions from your teacher. Solve them yourself, then reveal the answers.</span>
                  <details style={{ marginTop: '10px' }}>
                    <summary style={{ cursor: 'pointer', fontSize: '12px', color: 'var(--primary)' }}>Show questions</summary>
                    <div style={{ display: 'grid', gap: '10px', marginTop: '10px' }}>
                      {practiceQuestions.map((question, index) => (
                        <div key={question.id} className="practice-question-card">
                          <strong>{index + 1}. {question.questionText}</strong>
                          <div>A. {question.optionA} · B. {question.optionB} · C. {question.optionC} · D. {question.optionD}</div>
                          <details><summary>Reveal answer</summary><span>{question.correctOption}</span></details>
                        </div>
                      ))}
                    </div>
                  </details>
                </div>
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
                  <h3>{isTeacher ? `Prepare ${selectedTopic.title}` : `Ready to learn ${selectedTopic.title}?`}</h3>
                  <p>{isTeacher
                    ? 'Generate teaching notes and use the uploaded study material to prepare this topic.'
                    : 'Generate instant AI notes or test your understanding with a topic quiz.'}</p>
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
