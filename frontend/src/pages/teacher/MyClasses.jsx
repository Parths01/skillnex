import { useEffect, useState } from 'react'
import { getSchools, getClasses, getClassStudents } from '../../services/apiService'
import { Users, School, BookOpen, ChevronDown, ChevronUp, GraduationCap, Building2 } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'

export default function MyClasses() {
  const [schools, setSchools]   = useState([])
  const [classes, setClasses]   = useState([])
  const [students, setStudents] = useState({})
  const [selectedSchool, setSelectedSchool] = useState(null)
  const [expanded, setExpanded] = useState(null)
  const [loading, setLoading]   = useState(true)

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
      .then(r => setClasses(r.data || []))
      .catch(() => {})
  }, [selectedSchool])

  const loadStudents = async (classId) => {
    if (students[classId]) return
    try {
      const r = await getClassStudents(classId)
      setStudents(prev => ({ ...prev, [classId]: r.data || [] }))
    } catch {}
  }

  const toggle = (classId) => {
    const isOpen = expanded === classId
    setExpanded(isOpen ? null : classId)
    if (!isOpen) loadStudents(classId)
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading classes…</p></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><Users size={24} /> My Classes</h1>
          <p className="page-subtitle">Classes, enrolled students, and school overview.</p>
        </div>
      </div>

      {/* School selector */}
      {schools.length > 1 && (
        <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', flexWrap: 'wrap' }}>
          {schools.map(s => (
            <button
              key={s.id}
              className={selectedSchool?.id === s.id ? 'btn-primary' : 'btn-secondary'}
              onClick={() => setSelectedSchool(s)}
            >
              <Building2 size={14} /> {s.name}
            </button>
          ))}
        </div>
      )}

      {/* Stats strip */}
      <div className="stats-grid" style={{ marginBottom: '24px' }}>
        {[
          { label: 'Schools',  value: schools.length,  icon: Building2, color: '#059669' },
          { label: 'Classes',  value: classes.length,  icon: BookOpen,  color: '#0891B2' },
          { label: 'Students', value: Object.values(students).flat().length, icon: Users, color: '#7C3AED' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="stat-card">
            <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}><Icon size={20} /></div>
            <div className="stat-body"><div className="stat-value">{value}</div><div className="stat-label">{label}</div></div>
          </div>
        ))}
      </div>

      {/* Classes list */}
      {classes.length === 0 ? (
        <EmptyState icon={School} title="No classes found" message="Classes will appear here once created for this school." />
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          {classes.map(cls => (
            <div key={cls.id} className="card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', cursor: 'pointer' }} onClick={() => toggle(cls.id)}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                  <div style={{ width: '40px', height: '40px', borderRadius: 'var(--radius-sm)', background: 'rgba(5,150,105,0.12)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                    <GraduationCap size={20} color="#059669" />
                  </div>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '15px' }}>{cls.name}</div>
                    <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>Grade {cls.gradeLevel} · {cls.academicYear}</div>
                  </div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                  <span className="stats-chip" style={{ fontSize: '12px' }}>
                    <Users size={12} />{(students[cls.id] || []).length} students
                  </span>
                  {expanded === cls.id ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                </div>
              </div>

              {expanded === cls.id && (
                <div style={{ marginTop: '16px', borderTop: '1px solid var(--border)', paddingTop: '16px' }}>
                  {(students[cls.id] || []).length === 0 ? (
                    <p style={{ fontSize: '13px', color: 'var(--text-subtle)' }}>No students enrolled.</p>
                  ) : (
                    <div className="data-table-wrap">
                      <table className="data-table">
                        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th></tr></thead>
                        <tbody>
                          {(students[cls.id] || []).map(s => (
                            <tr key={s.id}>
                              <td style={{ fontWeight: 600 }}>{s.fullName || '—'}</td>
                              <td>{s.email}</td>
                              <td><span className="status-badge" style={{ background: 'rgba(8,145,178,0.12)', color: '#0891B2' }}>{s.role?.replace(/_/g, ' ')}</span></td>
                              <td><span className={`status-badge ${s.isActive ? 'success' : 'danger'}`}>{s.isActive ? 'Active' : 'Inactive'}</span></td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
