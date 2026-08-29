import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSchools, getClasses, getClassStudents } from '../../services/apiService'
import { School, Users, Building2, ChevronRight, BookOpen, GraduationCap, ChevronDown, ChevronUp } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'

export default function MyClass() {
  const [schools, setSchools]     = useState([])
  const [classes, setClasses]     = useState([])
  const [students, setStudents]   = useState({})
  const [selectedSchool, setSelectedSchool] = useState(null)
  const [expanded, setExpanded]   = useState(null)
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

  const toggleClass = (classId) => {
    if (expanded === classId) { setExpanded(null); return }
    setExpanded(classId)
    loadStudents(classId)
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading class data…</p></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><School size={24} /> My Class</h1>
          <p className="page-subtitle">Your school, class structure, and classmates.</p>
        </div>
      </div>

      {/* School Info */}
      {selectedSchool && (
        <div className="card" style={{ marginBottom: '24px', display: 'flex', alignItems: 'center', gap: '16px' }}>
          <div style={{ width: '52px', height: '52px', borderRadius: 'var(--radius-md)', background: 'var(--primary-subtle)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Building2 size={26} color="var(--primary)" />
          </div>
          <div style={{ flex: 1 }}>
            <div style={{ fontWeight: 700, fontSize: '18px', color: 'var(--text-main)' }}>{selectedSchool.name}</div>
            <div style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{selectedSchool.address} · {selectedSchool.email}</div>
          </div>
          <div className="stats-chip"><Users size={14} /><span>{classes.length} Classes</span></div>
        </div>
      )}

      {/* Classes */}
      {classes.length === 0 ? (
        <EmptyState icon={School} title="No classes found" message="Classes will appear here once assigned." />
      ) : (
        <div className="dashboard-section">
          <h2 className="section-heading"><GraduationCap size={18} /> Classes</h2>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
            {classes.map(cls => (
              <div key={cls.id} className="card">
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', cursor: 'pointer' }} onClick={() => toggleClass(cls.id)}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                    <div style={{ width: '38px', height: '38px', borderRadius: 'var(--radius-sm)', background: 'var(--primary-subtle)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                      <BookOpen size={18} color="var(--primary)" />
                    </div>
                    <div>
                      <div style={{ fontWeight: 700, fontSize: '15px', color: 'var(--text-main)' }}>{cls.name}</div>
                      <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>Grade {cls.gradeLevel} · {cls.academicYear}</div>
                    </div>
                  </div>
                  {expanded === cls.id ? <ChevronUp size={18} color="var(--text-subtle)" /> : <ChevronDown size={18} color="var(--text-subtle)" />}
                </div>

                {expanded === cls.id && (
                  <div style={{ marginTop: '16px', borderTop: '1px solid var(--border)', paddingTop: '16px' }}>
                    <div style={{ fontWeight: 600, fontSize: '13px', color: 'var(--text-muted)', marginBottom: '10px' }}>
                      <Users size={14} style={{ display: 'inline', marginRight: '4px' }} />
                      Students ({(students[cls.id] || []).length})
                    </div>
                    {(students[cls.id] || []).length === 0 ? (
                      <p style={{ fontSize: '13px', color: 'var(--text-subtle)' }}>No students enrolled yet.</p>
                    ) : (
                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
                        {(students[cls.id] || []).map(s => (
                          <div key={s.id} style={{ display: 'flex', alignItems: 'center', gap: '6px', padding: '4px 10px', borderRadius: 'var(--radius-sm)', background: 'var(--bg-section)', fontSize: '13px', color: 'var(--text-main)' }}>
                            <div style={{ width: '24px', height: '24px', borderRadius: '50%', background: 'var(--primary-subtle)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '11px', fontWeight: 700, color: 'var(--primary)' }}>
                              {(s.fullName || s.email || '?')[0].toUpperCase()}
                            </div>
                            {s.fullName || s.email}
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}
