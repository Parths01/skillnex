import { useState, useEffect } from 'react'
import { getSubjects } from '../services/apiService'
import { Link } from 'react-router-dom'
import { BookOpen, ChevronRight, Search, ShieldCheck, SlidersHorizontal, Sparkles } from 'lucide-react'
import { useAuth } from '../context/auth-context'
import toast from 'react-hot-toast'
import AcademicManagement from '../components/AcademicManagement'

export default function SubjectsPage() {
  const { userRole } = useAuth()
  const { user } = useAuth()
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [error, setError] = useState(false)
  const [retry, setRetry] = useState(0)
  const [showCatalog, setShowCatalog] = useState(false)

  useEffect(() => {
    let active = true
    getSubjects()
      .then(({ data }) => {
        if (active) { setSubjects(data || []); setError(false) }
      })
      .catch(() => { if (active) { setError(true); toast.error('Failed to load subjects') } })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [userRole, user?.id, retry])

  const ownSubjects = subjects.filter(subject => subject.teacherId != null && String(subject.teacherId) === String(user?.id))
  const visibleSubjects = userRole === 'teacher' && !showCatalog ? ownSubjects : subjects
  const filtered = visibleSubjects.filter(s =>
    s.name?.toLowerCase().includes(search.toLowerCase())
  )
  const uniqueSubjects = new Set(subjects.map(subject => subject.name)).size

  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Loading subjects…</p>
    </div>
  )

  return (
    <div className="subjects-page subjects-workspace">
      <div className="subjects-workspace-header">
        <div>
          <div className="subjects-eyebrow"><BookOpen size={14} /> {userRole === 'admin' ? 'Administration' : 'Learning'} <span>/</span> Curriculum</div>
          <h1>Subjects</h1>
          <p>{userRole === 'admin' ? 'Review and organize the learning catalog across your platform.' : userRole === 'teacher' ? 'Manage your teaching subjects, topics and private study materials.' : 'Browse available subjects and explore AI-generated notes for each topic.'}</p>
        </div>
        {userRole === 'admin' && <span className="subjects-admin-badge"><ShieldCheck size={13} /> Admin view</span>}
      </div>

      <div className="subjects-stats">
        <div><span>Total subjects</span><strong>{userRole === 'teacher' ? ownSubjects.length : subjects.length}</strong><small>{userRole === 'teacher' ? 'Assigned to you' : 'Available to you'}</small></div>
        <div><span>Unique courses</span><strong>{uniqueSubjects}</strong><small>Across all classes</small></div>
        <div><span>AI learning</span><strong><Sparkles size={17} /> Study tools</strong><small>AI subject to quota</small></div>
      </div>

      {(userRole === 'admin' || userRole === 'teacher') && (
        <AcademicManagement isAdmin={userRole === 'admin'} onSubjectCreated={subject => setSubjects(current => [...current, subject])} />
      )}

      {error && <div role="alert"><p>Subjects could not be loaded.</p><button className="btn-outline" onClick={() => { setLoading(true); setRetry(value => value + 1) }}>Retry subjects</button></div>}
      {userRole === 'teacher' && <button className="btn-outline" aria-pressed={showCatalog} onClick={() => setShowCatalog(value => !value)}>{showCatalog ? 'Show my teaching subjects' : 'Browse available catalog'}</button>}
      <div className="subjects-toolbar">
        <div className="subjects-search search-bar">
          <Search size={16} />
          <input type="text" placeholder="Search subjects…" value={search} onChange={e => setSearch(e.target.value)} />
        </div>
        <span className="subjects-results"><SlidersHorizontal size={14} /> Showing {filtered.length} of {visibleSubjects.length}</span>
      </div>

      {filtered.length === 0 ? (
        <div className="empty-state">
          <BookOpen size={48} />
          <h3>No subjects found</h3>
          <p>{error ? 'Unable to load subjects.' : visibleSubjects.length === 0 ? (userRole === 'teacher' && !showCatalog ? 'No teaching subjects assigned yet. Create a standalone subject or ask an administrator to assign you.' : 'No subjects are available yet.') : 'Try a different search term.'}</p>
        </div>
      ) : (
        <div className="subjects-grid subjects-workspace-grid">
          {filtered.map(subject => (
            <Link key={subject.id} to={`/subjects/${subject.id}`} className="subject-card subject-workspace-card">
              <div className="subject-icon">
                <BookOpen size={28} />
              </div>
              <div className="subject-info">
                <h3>{subject.name}</h3>
                <p>{subject.description || 'Explore topics, notes, quizzes, and learning resources.'}</p>
                <span className="subject-card-meta"><Sparkles size={12} /> {userRole === 'teacher' && ownSubjects.some(item => item.id === subject.id) ? 'Manage subject' : 'Browse subject'} <ChevronRight size={14} /></span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
