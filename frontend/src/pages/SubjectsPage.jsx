import { useState, useEffect } from 'react'
import { getSubjects } from '../services/apiService'
import { Link } from 'react-router-dom'
import { BookOpen, ChevronRight, Search } from 'lucide-react'
import toast from 'react-hot-toast'

export default function SubjectsPage() {
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')

  useEffect(() => {
    getSubjects()
      .then(({ data }) => setSubjects(data || []))
      .catch(() => toast.error('Failed to load subjects'))
      .finally(() => setLoading(false))
  }, [])

  const filtered = subjects.filter(s =>
    s.name?.toLowerCase().includes(search.toLowerCase())
  )

  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Loading subjects…</p>
    </div>
  )

  return (
    <div className="subjects-page">
      <div className="page-header">
        <BookOpen size={24} />
        <div>
          <h2>Subjects</h2>
          <p>Browse subjects and explore AI-generated notes for each topic.</p>
        </div>
      </div>

      <div className="search-bar">
        <Search size={18} />
        <input
          type="text"
          placeholder="Search subjects…"
          value={search}
          onChange={e => setSearch(e.target.value)}
        />
      </div>

      {filtered.length === 0 ? (
        <div className="empty-state">
          <BookOpen size={48} />
          <h3>No subjects found</h3>
          <p>{subjects.length === 0 ? 'Your school admin hasn\'t added subjects yet.' : 'Try a different search term.'}</p>
        </div>
      ) : (
        <div className="subjects-grid">
          {filtered.map(subject => (
            <Link key={subject.id} to={`/subjects/${subject.id}`} className="subject-card">
              <div className="subject-icon">
                <BookOpen size={28} />
              </div>
              <div className="subject-info">
                <h3>{subject.name}</h3>
                {subject.description && <p>{subject.description}</p>}
              </div>
              <ChevronRight size={18} />
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
