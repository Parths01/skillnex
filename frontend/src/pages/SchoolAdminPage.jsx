import { useEffect, useState } from 'react'
import { useAuth } from '../context/AuthContext'
import {
  getSchools, registerSchool, getClasses, createClass, getClassStudents
} from '../services/apiService'
import {
  Building2, Plus, Users, BookOpen, ChevronDown,
  GraduationCap, School, RefreshCw
} from 'lucide-react'
import toast from 'react-hot-toast'

export default function SchoolAdminPage() {
  const { user } = useAuth()
  const [schools, setSchools] = useState([])
  const [classes, setClasses] = useState([])
  const [selectedSchool, setSelectedSchool] = useState(null)
  const [students, setStudents] = useState({})
  const [loading, setLoading] = useState(true)
  const [showSchoolForm, setShowSchoolForm] = useState(false)
  const [showClassForm, setShowClassForm] = useState(false)
  const [schoolForm, setSchoolForm] = useState({ name: '', email: '', address: '', phone: '' })
  const [classForm, setClassForm] = useState({ name: '', gradeLevel: '', academicYear: '2026-2027' })

  useEffect(() => {
    getSchools()
      .then(r => {
        setSchools(r.data || [])
        if (r.data?.length > 0) setSelectedSchool(r.data[0])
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
    try {
      const r = await getClassStudents(classId)
      setStudents(prev => ({ ...prev, [classId]: r.data || [] }))
    } catch {}
  }

  const handleRegisterSchool = async (e) => {
    e.preventDefault()
    try {
      const res = await registerSchool({ ...schoolForm, adminId: user?.id })
      setSchools(prev => [...prev, res.data])
      setSelectedSchool(res.data)
      setShowSchoolForm(false)
      setSchoolForm({ name: '', email: '', address: '', phone: '' })
      toast.success('School registered!')
    } catch {
      toast.error('Failed to register school')
    }
  }

  const handleCreateClass = async (e) => {
    e.preventDefault()
    if (!selectedSchool) return
    try {
      const res = await createClass({ ...classForm, schoolId: selectedSchool.id })
      setClasses(prev => [...prev, res.data])
      setShowClassForm(false)
      setClassForm({ name: '', gradeLevel: '', academicYear: '2026-2027' })
      toast.success('Class created!')
    } catch {
      toast.error('Failed to create class')
    }
  }

  if (loading) return (
    <div className="page-loading"><div className="spinner" /><p>Loading school data…</p></div>
  )

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">
            <Building2 size={26} />
            School Administration
          </h1>
          <p className="page-subtitle">Manage schools, classes, and student enrollments</p>
        </div>
        <button className="btn-primary" onClick={() => setShowSchoolForm(!showSchoolForm)}>
          <Plus size={16} /> Register School
        </button>
      </div>

      {/* Register School Form */}
      {showSchoolForm && (
        <div className="admin-form-card">
          <h3 className="form-card-title"><School size={18} /> Register New School</h3>
          <form onSubmit={handleRegisterSchool} className="admin-form">
            <div className="form-row">
              <input className="form-input" placeholder="School Name" required
                value={schoolForm.name} onChange={e => setSchoolForm(f => ({ ...f, name: e.target.value }))} />
              <input className="form-input" type="email" placeholder="Contact Email" required
                value={schoolForm.email} onChange={e => setSchoolForm(f => ({ ...f, email: e.target.value }))} />
            </div>
            <div className="form-row">
              <input className="form-input" placeholder="Address"
                value={schoolForm.address} onChange={e => setSchoolForm(f => ({ ...f, address: e.target.value }))} />
              <input className="form-input" placeholder="Phone"
                value={schoolForm.phone} onChange={e => setSchoolForm(f => ({ ...f, phone: e.target.value }))} />
            </div>
            <div className="form-actions">
              <button type="button" className="btn-secondary" onClick={() => setShowSchoolForm(false)}>Cancel</button>
              <button type="submit" className="btn-primary">Register</button>
            </div>
          </form>
        </div>
      )}

      {/* School selector */}
      {schools.length > 0 && (
        <div className="school-selector">
          {schools.map(s => (
            <button
              key={s.id}
              className={`school-chip ${selectedSchool?.id === s.id ? 'school-chip--active' : ''}`}
              onClick={() => setSelectedSchool(s)}
            >
              <Building2 size={14} />
              {s.name}
            </button>
          ))}
        </div>
      )}

      {selectedSchool && (
        <>
          {/* School info */}
          <div className="school-info-card">
            <div>
              <h2 style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--text-main)', marginBottom: '4px' }}>
                {selectedSchool.name}
              </h2>
              <p style={{ color: 'var(--text-muted)', fontSize: '13px' }}>{selectedSchool.email} · {selectedSchool.address}</p>
            </div>
            <div className="school-meta">
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.35rem', color: 'var(--text-muted)', fontSize: '0.85rem' }}>
                <Users size={14} /> {classes.length} Classes
              </span>
            </div>
          </div>

          {/* Classes */}
          <div className="section-header">
            <h2 className="section-heading"><GraduationCap size={18} /> Classes</h2>
            <button className="btn-secondary" onClick={() => setShowClassForm(!showClassForm)}>
              <Plus size={14} /> New Class
            </button>
          </div>

          {showClassForm && (
            <div className="admin-form-card">
              <h3 className="form-card-title">Create New Class</h3>
              <form onSubmit={handleCreateClass} className="admin-form">
                <div className="form-row">
                  <input className="form-input" placeholder="Class Name" required
                    value={classForm.name} onChange={e => setClassForm(f => ({ ...f, name: e.target.value }))} />
                  <input className="form-input" placeholder="Grade Level (e.g. Class 10)"
                    value={classForm.gradeLevel} onChange={e => setClassForm(f => ({ ...f, gradeLevel: e.target.value }))} />
                  <input className="form-input" placeholder="Academic Year"
                    value={classForm.academicYear} onChange={e => setClassForm(f => ({ ...f, academicYear: e.target.value }))} />
                </div>
                <div className="form-actions">
                  <button type="button" className="btn-secondary" onClick={() => setShowClassForm(false)}>Cancel</button>
                  <button type="submit" className="btn-primary">Create Class</button>
                </div>
              </form>
            </div>
          )}

          <div className="class-grid">
            {classes.map(cls => (
              <div key={cls.id} className="class-card">
                <div className="class-card-header">
                  <div className="class-icon"><GraduationCap size={18} /></div>
                  <span className="class-grade">{cls.gradeLevel}</span>
                </div>
                <h3 className="class-name">{cls.name}</h3>
                <p style={{ color: 'var(--text-muted)', fontSize: '12px' }}>{cls.academicYear}</p>
                <div className="class-card-footer">
                  <span style={{ color: 'var(--text-muted)', fontSize: '12px', display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
                    <Users size={13} /> {(students[cls.id] || []).length} Students
                  </span>
                  <button
                    className="btn-sm"
                    onClick={() => loadStudents(cls.id)}
                  >
                    <RefreshCw size={12} /> Load Students
                  </button>
                </div>
                {students[cls.id] && (
                  <div className="student-list">
                    {students[cls.id].length === 0 ? (
                      <p style={{ color: 'var(--text-subtle)', fontSize: '12px' }}>No students enrolled</p>
                    ) : (
                      students[cls.id].map(s => (
                        <div key={s.id} className="student-chip">
                          <div className="avatar-sm">{(s.fullName || 'U')[0]}</div>
                          <span>{s.fullName}</span>
                        </div>
                      ))
                    )}
                  </div>
                )}
              </div>
            ))}
            {classes.length === 0 && (
              <div className="empty-state" style={{ gridColumn: '1/-1' }}>
                <GraduationCap size={40} />
                <p>No classes yet. Create your first class!</p>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  )
}
