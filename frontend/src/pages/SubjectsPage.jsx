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

  useEffect(() => {
    getSubjects()
      .then(({ data }) => {
        // The Subjects page is the shared curriculum catalog. Teachers can
        // browse every published subject; ownership is enforced on actions
        // such as creating exams and managing questions.
        setSubjects(data || [])
      })
      .catch(() => toast.error('Failed to load subjects'))
      .finally(() => setLoading(false))
  }, [userRole, user?.id])

  const filtered = subjects.filter(s =>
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
          <p>{userRole === 'admin' ? 'Review and organize the learning catalog across your platform.' : 'Browse all subjects and explore AI-generated notes for each topic.'}</p>
        </div>
        {userRole === 'admin' && <span className="subjects-admin-badge"><ShieldCheck size={13} /> Admin view</span>}
      </div>

      <div className="subjects-stats">
        <div><span>Total subjects</span><strong>{subjects.length}</strong><small>Published in catalog</small></div>
        <div><span>Unique courses</span><strong>{uniqueSubjects}</strong><small>Across all classes</small></div>
        <div><span>AI learning</span><strong><Sparkles size={17} /> Ready</strong><small>Notes available by topic</small></div>
      </div>

      {(userRole === 'admin' || userRole === 'teacher') && (
        <AcademicManagement isAdmin={userRole === 'admin'} onSubjectCreated={subject => setSubjects(current => [...current, subject])} />
      )}

      <div className="subjects-toolbar">
        <div className="subjects-search search-bar">
          <Search size={16} />
          <input type="text" placeholder="Search subjects…" value={search} onChange={e => setSearch(e.target.value)} />
        </div>
        <span className="subjects-results"><SlidersHorizontal size={14} /> Showing {filtered.length} of {subjects.length}</span>
      </div>

      {filtered.length === 0 ? (
        <div className="empty-state">
          <BookOpen size={48} />
          <h3>No subjects found</h3>
          <p>{subjects.length === 0 ? 'No subjects have been added yet.' : 'Try a different search term.'}</p>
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
                <span className="subject-card-meta"><Sparkles size={12} /> AI-assisted learning <ChevronRight size={14} /></span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
