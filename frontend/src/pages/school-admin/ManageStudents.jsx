import { useEffect, useState } from 'react'
import { getSchools, getClasses, getClassStudents } from '../../services/apiService'
import { Users, Search, UserPlus, School } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import RoleTag from '../../components/ui/RoleTag'

export default function ManageStudents() {
  const [schools, setSchools]     = useState([])
  const [classes, setClasses]     = useState([])
  const [students, setStudents]   = useState([])
  const [selectedSchool, setSelectedSchool] = useState(null)
  const [search, setSearch]       = useState('')
  const [loading, setLoading]     = useState(true)

  useEffect(() => {
    getSchools()
      .then(r => {
        const s = r.data || []
        setSchools(s)
        if (s.length > 0) setSelectedSchool(s[0])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    if (!selectedSchool) return
    getClasses(selectedSchool.id)
      .then(async r => {
        const cls = r.data || []
        setClasses(cls)
        const stPromises = cls.map(c => getClassStudents(c.id).then(sr => (sr.data || []).map(s => ({ ...s, className: c.name }))).catch(() => []))
        const all = (await Promise.all(stPromises)).flat()
        setStudents(all)
      })
      .catch(() => {})
  }, [selectedSchool])

  const filtered = students.filter(s =>
    !search || s.fullName?.toLowerCase().includes(search.toLowerCase()) || s.email?.toLowerCase().includes(search.toLowerCase())
  )

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><Users size={24} /> Students</h1>
          <p className="page-subtitle">View and manage enrolled students across all classes.</p>
        </div>
      </div>

      {/* School tabs */}
      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', flexWrap: 'wrap' }}>
        {schools.map(s => (
          <button key={s.id} className={selectedSchool?.id === s.id ? 'btn-primary' : 'btn-secondary'} onClick={() => setSelectedSchool(s)}>
            <School size={14} /> {s.name}
          </button>
        ))}
      </div>

      {/* Search */}
      <div style={{ position: 'relative', marginBottom: '20px', maxWidth: '400px' }}>
        <Search size={15} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-subtle)' }} />
        <input className="form-input" placeholder="Search students…" value={search}
          onChange={e => setSearch(e.target.value)} style={{ paddingLeft: '36px' }} />
      </div>

      {/* Stats */}
      <div style={{ display: 'flex', gap: '12px', marginBottom: '20px', flexWrap: 'wrap' }}>
        <div className="stats-chip"><Users size={14} /><span>{filtered.length} Students</span></div>
        <div className="stats-chip" style={{ background: 'rgba(180,83,9,0.1)', color: '#B45309' }}>
          <School size={14} /><span>{classes.length} Classes</span>
        </div>
      </div>

      {loading ? (
        <div className="page-loading"><div className="spinner" /><p>Loading students…</p></div>
      ) : filtered.length === 0 ? (
        <EmptyState icon={Users} title="No students found" message="Students will appear here once enrolled in classes." />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr><th>Name</th><th>Email</th><th>Class</th><th>Role</th><th>Status</th></tr>
            </thead>
            <tbody>
              {filtered.map(s => (
                <tr key={s.id}>
                  <td>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                      <div style={{ width: '32px', height: '32px', borderRadius: '50%', background: 'var(--primary-subtle)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '13px', fontWeight: 700, color: 'var(--primary)' }}>
                        {(s.fullName || s.email || '?')[0].toUpperCase()}
                      </div>
                      <span style={{ fontWeight: 600 }}>{s.fullName || '—'}</span>
                    </div>
                  </td>
                  <td style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{s.email}</td>
                  <td>{s.className || '—'}</td>
                  <td><RoleTag role={s.role} /></td>
                  <td><span className={`status-badge ${s.isActive ? 'success' : 'danger'}`}>{s.isActive ? 'Active' : 'Inactive'}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
