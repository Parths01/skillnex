import AiPrivacyNotice from '../components/ui/AiPrivacyNotice'
import './subject-management.css'
import { useState, useEffect } from 'react'
import { useParams, useSearchParams, Link, useNavigate } from 'react-router-dom'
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
  return <SubjectWorkspace key={id} />
}

function SubjectWorkspace() {
  const { id } = useParams()
  const navigate = useNavigate()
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
  const [materialsError, setMaterialsError] = useState(false)
  const [materialsLoading, setMaterialsLoading] = useState(true)
  const [materialRetry, setMaterialRetry] = useState(0)
  const [managementError, setManagementError] = useState('')
  const [editing, setEditing] = useState(null)
  const [pending, setPending] = useState(false)
  const [loadError, setLoadError] = useState(false)
  const [loadRetry, setLoadRetry] = useState(0)
  const [materialTopicId, setMaterialTopicId] = useState('')
  const [draft, setDraft] = useState({ title: '', content: '', topicId: '' })

  const errorMessage = (error, fallback) => error.response?.status === 409
    ? 'This item has linked material or learning history and cannot be deleted.'
    : error.response?.data?.message || fallback
  const startEdit = (kind, value) => {
    setEditing({ kind, id: value.id, title: value.title || value.name, description: value.description || '',
      topicId: value.topicId || '', content: value.content || '', orderIndex: value.orderIndex ?? 0, textNote: value.textNote })
    setManagementError('')
  }
  const editItem = async event => {
    event.preventDefault(); setPending(true); setManagementError('')
    try {
      const path = editing.kind === 'subject' ? `/api/subjects/${id}` :
        `/api/subjects/${id}/${editing.kind === 'topic' ? 'topics' : 'materials'}/${editing.id}`
      const body = editing.kind === 'subject' ? { name: editing.title.trim(), description: editing.description } :
        editing.kind === 'topic' ? { title: editing.title.trim(), description: editing.description, orderIndex: Number(editing.orderIndex) } :
        { title: editing.title.trim(), topicId: editing.topicId ? Number(editing.topicId) : null, ...(editing.textNote && editing.content.trim() ? { content: editing.content.trim() } : {}) }
      const { data } = await api.put(path, body)
      if (editing.kind === 'subject') setSubject(data)
      if (editing.kind === 'topic') {
        setTopics(previous => previous.map(topic => topic.id === data.id ? data : topic).sort((a,b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0)))
        if (selectedTopic?.id === data.id) setSelectedTopic(data)
      }
      if (editing.kind === 'material') {
        setMaterials(previous => previous.map(item => item.id === data.id ? data : item))
        setViewingMaterial(null); setMaterialContent('')
      }
      setEditing(null); toast.success('Changes saved')
    } catch (error) { setManagementError(errorMessage(error, 'Could not save changes')) }
    finally { setPending(false) }
  }
  const deleteItem = async () => {
    setPending(true); setManagementError('')
    try {
      const path = editing.kind === 'delete subject' ? `/api/subjects/${id}` :
        `/api/subjects/${id}/${editing.kind === 'delete topic' ? 'topics' : 'materials'}/${editing.id}`
      await api.delete(path)
      if (editing.kind === 'delete subject') { navigate('/subjects'); return }
      if (editing.kind === 'delete topic') {
        setTopics(previous => previous.filter(topic => topic.id !== editing.id))
        if (selectedTopic?.id === editing.id) { setSelectedTopic(topics.find(topic => topic.id !== editing.id) || null); setNotes('') }
        if (String(editing.id) === String(materialTopicId)) setMaterialTopicId('')
        if (String(editing.id) === String(draft.topicId)) setDraft(previous => ({ ...previous, topicId: '' }))
      }
      if (editing.kind === 'delete material') {
        setMaterials(previous => previous.filter(item => item.id !== editing.id))
        if (viewingMaterial?.id === editing.id) { setViewingMaterial(null); setMaterialContent('') }
      }
      setEditing(null); toast.success('Deleted')
    } catch (error) { setManagementError(errorMessage(error, 'Could not delete item')) }
    finally { setPending(false) }
  }
  const saveDraft = async event => {
    event.preventDefault(); setPending(true); setManagementError('')
    try {
      const { data } = await api.post(`/api/subjects/${id}/materials/notes`, {
        title: draft.title.trim(), content: draft.content.trim(), topicId: draft.topicId ? Number(draft.topicId) : null,
      })
      setMaterials(previous => [data, ...previous]); setDraft({ title: '', content: '', topicId: '' })
      toast.success('Private study note saved')
    } catch (error) { setManagementError(errorMessage(error, 'Could not save note')) }
    finally { setPending(false) }
  }
  const editMaterial = async material => {
    if (!material.textNote) { startEdit('material', material); return }
    setMaterialLoading(true)
    try {
      const { data } = await getSubjectMaterialContent(id, material.id)
      startEdit('material', { ...material, content: data })
    } catch { toast.error('Could not load note for editing') }
    finally { setMaterialLoading(false) }
  }

  useEffect(() => {
    let active = true
    setLoading(true); setLoadError(false); setMaterials([]); setViewingMaterial(null); setMaterialContent(''); setEditing(null)
    Promise.all([getSubject(id), getTopics(id), isStudent ? getPracticeQuestions(id).catch(() => ({ data: [] })) : Promise.resolve({ data: [] })])
      .then(([{ data: sub }, { data: tops }, { data: practice }]) => {
        if (!active) return
        setSubject(sub); setTopics(tops || []); setPracticeQuestions(practice || [])
        setSelectedTopic(tops?.find(topic => String(topic.id) === requestedTopicId) || tops?.[0] || null); setNotes('')
      })
      .catch(() => { if (active) { setSubject(null); setLoadError(true) } })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id, requestedTopicId, isStudent, loadRetry])

  useEffect(() => {
    if (!canManage || String(subject?.id) !== String(id)) return
    let active = true
    getSubjectMaterials(id).then(({ data }) => {
      if (active) { setMaterials(data || []); setMaterialsError(false); setMaterialsLoading(false) }
    }).catch(() => { if (active) { setMaterialsError(true); setMaterialsLoading(false) } })
    return () => { active = false }
  }, [canManage, subject?.id, id, materialRetry])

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
    const uploadForm = event.currentTarget
    setUploadingMaterial(true)
    try {
      const form = new FormData()
      form.append('title', materialTitle.trim())
      form.append('file', materialFile)
      if (materialTopicId) form.append('topicId', materialTopicId)
      const { data } = await uploadSubjectMaterial(id, form)
      setMaterials(current => [data, ...current])
      setMaterialTitle('')
      setMaterialFile(null)
      setMaterialTopicId('')
      uploadForm.reset()
      toast.success('PDF text saved to private study materials')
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
  if (loadError || !subject) return <div className="empty-state" role="alert"><p>Subject could not be loaded or you do not have access.</p><button className="btn-outline" onClick={() => setLoadRetry(value => value + 1)}>Retry</button><Link to="/subjects">Back to subjects</Link></div>

  return (
    <div className={`topic-page ${canManage ? 'teacher-subject-page' : ''}`}>
      {canManage && (
        <>
        <header className="teacher-subject-header">
          <div>
            <div className="teacher-eyebrow"><BookOpen size={13} /><span>TEACHING / SUBJECTS</span></div>
            <h1>{subject.name}</h1>
            <p>Manage private study materials and prepare AI-assisted drafts for this subject.</p>
          </div>
          <div style={{display:'flex', flexWrap:'wrap', gap:8}}><button className="btn-outline" onClick={() => startEdit('subject', subject)}>Edit subject</button><button className="btn-outline" onClick={() => startEdit('delete subject', subject)}>Delete subject</button></div>
        </header>
        <section className="teacher-panel" style={{ gridColumn: '1 / -1' }}>
          <div className="teacher-panel-heading"><div><h2><BookOpen size={17} /> Add a topic</h2><p>Create a new topic in {subject.name}.</p></div></div>
          <form className="teacher-knowledge-form" onSubmit={handleCreateTopic} style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 180px), 1fr))' }}>
            <label><span>Topic title</span><input required maxLength={255} value={newTopic.title} onChange={event => setNewTopic(previous => ({ ...previous, title: event.target.value }))} placeholder="e.g. Introduction to arrays" /></label>
            <label><span>Description</span><input maxLength={4000} value={newTopic.description} onChange={event => setNewTopic(previous => ({ ...previous, description: event.target.value }))} placeholder="Learning objectives" /></label>
            <button className="btn-primary" disabled={creatingTopic}>{creatingTopic ? 'Creating…' : 'Create topic'}</button>
          </form>
        </section>
        {editing && <section className="teacher-panel" style={{gridColumn:'1/-1'}}>
          <h2>{editing.kind.startsWith('delete') ? 'Confirm deletion' : `Edit ${editing.kind}`}</h2>
          {editing.kind.startsWith('delete') ? <div>
            <p>Delete {editing.title}? Items linked to learning history cannot be deleted.</p>
            <button className="btn-primary" disabled={pending} onClick={deleteItem}>Confirm delete</button>
          </div> : <form className="teacher-knowledge-form" onSubmit={editItem}>
            <label><span>Edit title</span><input required maxLength={editing.kind === 'subject' ? 160 : 255} value={editing.title} onChange={e => setEditing(previous => ({...previous,title:e.target.value}))} /></label>
            {editing.kind !== 'material' && <label><span>Edit description</span><textarea maxLength={editing.kind === 'subject' ? 2000 : 4000} value={editing.description} onChange={e => setEditing(previous => ({...previous,description:e.target.value}))} /></label>}
            {editing.kind === 'topic' && <label><span>Order index</span><input type="number" min="0" required value={editing.orderIndex} onChange={e => setEditing(previous => ({...previous,orderIndex:e.target.value}))} /></label>}
            {editing.kind === 'material' && <label><span>Material topic</span><select value={editing.topicId} onChange={e => setEditing(previous => ({...previous,topicId:e.target.value}))}><option value="">Subject-wide</option>{topics.map(topic => <option key={topic.id} value={topic.id}>{topic.title}</option>)}</select></label>}
            {editing.textNote && <label><span>Edit note content</span><textarea rows={8} required maxLength={120000} value={editing.content} onChange={e => setEditing(previous => ({...previous,content:e.target.value}))} /></label>}
            <button className="btn-primary" disabled={pending}>Save changes</button>
          </form>}
          <button className="btn-outline" disabled={pending} onClick={() => setEditing(null)}>Cancel</button>
        </section>}
        {managementError && <p role="alert" style={{gridColumn:'1/-1'}}>{managementError}</p>}
        {isTeacher && <section className="teacher-knowledge-card">
          <div className="teacher-knowledge-copy">
            <div className="teacher-knowledge-icon"><Sparkles size={18} /></div>
            <div>
              <span className="eyebrow">PRIVATE STUDY MATERIALS</span>
              <h3>Upload study material</h3>
              <p>Upload a text-based PDF to your private subject workspace. Extracted text stays in Skillnex and is not sent to Gemini.</p>
            </div>
          </div>
          <form className="teacher-knowledge-form" onSubmit={handleMaterialUpload}>
            <label>
              <span>Material title</span>
              <input required maxLength={255} value={materialTitle} onChange={e => setMaterialTitle(e.target.value)} placeholder="e.g. Chapter 1 notes" />
            </label>
            <label>
              <span>PDF file</span>
              <input required type="file" accept="application/pdf,.pdf" onChange={e => setMaterialFile(e.target.files?.[0] || null)} />
            </label>
            <label><span>PDF topic</span><select value={materialTopicId} onChange={e => setMaterialTopicId(e.target.value)}><option value="">Subject-wide</option>{topics.map(topic => <option key={topic.id} value={topic.id}>{topic.title}</option>)}</select></label>
            <button className="btn-primary" disabled={uploadingMaterial || pending || materialsLoading || materialsError}>{uploadingMaterial ? 'Processing…' : 'Upload PDF'}</button>
          </form>
          <div className="teacher-knowledge-footer">
            <span>PDF only · 5 MiB max · Local text preview · No AI upload</span>
            {materials.length > 0 && <strong>{materials.length} PDF{materials.length > 1 ? 's' : ''} available</strong>}
          </div>
        </section>}
        {isTeacher && <section className="teacher-panel" style={{gridColumn:'1/-1'}}>
          <h2><FileText size={16}/> Write a private study note</h2>
          <p>Review your own academic material before saving. Notes are available to authorized subject staff, not to Gemini.</p>
          <form className="teacher-knowledge-form" onSubmit={saveDraft}>
            <label><span>Note title</span><input required maxLength={255} value={draft.title} onChange={e => setDraft(previous => ({...previous,title:e.target.value}))}/></label>
            <label><span>Note topic</span><select value={draft.topicId} onChange={e => setDraft(previous => ({...previous,topicId:e.target.value}))}><option value="">Subject-wide</option>{topics.map(topic => <option key={topic.id} value={topic.id}>{topic.title}</option>)}</select></label>
            <label><span>Note content</span><textarea required rows={6} maxLength={120000} value={draft.content} onChange={e => setDraft(previous => ({...previous,content:e.target.value}))}/></label>
            <button disabled={pending || uploadingMaterial || materialsLoading || materialsError} className="btn-primary">Save private note</button>
          </form>
        </section>}
        </>
      )}
      {canManage && (
        <section className="teacher-panel teacher-materials-panel">
          <div className="teacher-panel-heading">
            <div>
              <h2><FileText size={17} /> Study materials</h2>
              <p>Review local PDFs and private notes saved for {subject.name}. They are not used as AI context.</p>
            </div>
            <span className="teacher-status">{materials.length} saved</span>
          </div>
          {materialsLoading ? <p role="status">Loading private materials…</p> : materialsError ? <div role="alert">Materials could not be loaded. <button className="btn-outline" onClick={() => { setMaterialsLoading(true); setMaterialRetry(value => value + 1) }}>Retry materials</button></div> : materials.length === 0 ? (
            <div className="teacher-empty teacher-materials-empty">
              <FileText size={24} />
              <span>No study materials saved yet</span>
              <small>{isTeacher ? "Upload a PDF or write a private note above." : 'The assigned teacher can upload PDFs for this subject.'}</small>
            </div>
          ) : (
            <div className="teacher-material-list">
              {materials.map(material => (
                <div className="teacher-material-row" key={material.id}>
                  <span className="teacher-material-icon"><FileText size={16} /></span>
                  <div>
                    <strong>{material.title}</strong>
                    <small>{material.fileName}{material.topicId ? ` · ${topics.find(topic => topic.id === material.topicId)?.title || 'Linked topic'}` : ' · subject-wide material'}</small>
                  </div>
                  <button className="teacher-material-view" onClick={() => handleViewMaterial(material)} disabled={materialLoading}>
                    <Eye size={14} /> {viewingMaterial?.id === material.id ? 'Hide' : 'View'}
                  </button>
                  <button className="btn-outline" disabled={materialLoading || pending} onClick={() => editMaterial(material)}>Edit material</button>
                  <button className="btn-outline" disabled={materialLoading || pending} onClick={() => startEdit('delete material', material)}>Delete material</button>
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
              <pre className="subject-preview-text">{materialContent}</pre>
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
                {canManage && <div style={{display:'flex', flexWrap:'wrap',gap:8}}><button className="btn-outline" onClick={() => startEdit('topic', selectedTopic)}>Edit topic</button><button className="btn-outline" onClick={() => startEdit('delete topic', selectedTopic)}>Delete topic</button></div>}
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
                {canManage && isTeacher && <button onClick={() => { setDraft({title: selectedTopic.title + ' — study notes', content: notes, topicId: selectedTopic.id}); toast.success('Draft copied to the private note form above; review before saving') }}>Use as private note draft</button>}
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
                    ? 'Generate an academic draft; review it before saving a private note. Uploaded materials are not sent to AI.'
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
