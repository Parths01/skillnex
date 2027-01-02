import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { BookOpen, CheckCircle2, ChevronRight, GraduationCap, RefreshCw, Users } from 'lucide-react'
import { useAuth } from '../../context/auth-context'
import { getClasses, getClassStudents } from '../../services/apiService'
import EmptyState from '../../components/ui/EmptyState'

function enrollmentDate(value) {
  if (!value) return 'Date unavailable'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? 'Date unavailable' : date.toLocaleDateString()
}

export default function TeacherClasses() {
  const { user } = useAuth()
  if (!user?.id) return <div className="page-loading" role="status"><div className="spinner" /><p>Loading teacher account…</p></div>
  return <TeacherClassesWorkspace key={user.id} userId={user.id} />
}

function TeacherClassesWorkspace({ userId }) {
  const [classes, setClasses] = useState([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState(false)
  const [reload, setReload] = useState(0)
  const [selected, setSelected] = useState(null)
  const [roster, setRoster] = useState([])
  const [rosterLoading, setRosterLoading] = useState(false)
  const [rosterError, setRosterError] = useState(null)
  const [rosterReload, setRosterReload] = useState(0)

  useEffect(() => {
    if (!userId) return
    let active = true
    getClasses()
      .then(({ data }) => {
        if (active) { setClasses(data || []); setListError(false) }
      })
      .catch(() => {
        if (active) { setClasses([]); setListError(true) }
      })
      .finally(() => { if (active) setListLoading(false) })
    return () => { active = false }
  }, [userId, reload])

  useEffect(() => {
    if (!selected || !userId) return
    let active = true
    getClassStudents(selected.id)
      .then(({ data }) => {
        if (active) { setRoster(data || []); setRosterError(null) }
      })
      .catch(error => {
        if (active) {
          setRoster([])
          setRosterError(error.response?.status === 403 || error.response?.status === 404
            ? 'You no longer have access to this class roster. Refresh your class list.'
            : 'Could not load the class roster. Please try again.')
        }
      })
      .finally(() => { if (active) setRosterLoading(false) })
    return () => { active = false }
  }, [selected, rosterReload, userId])

  const chooseClass = cls => {
    if (selected?.id === cls.id) return
    setRoster([])
    setRosterError(null)
    setRosterLoading(true)
    setSelected(cls)
  }
  const refreshClasses = () => {
    setListLoading(true)
    setListError(false)
    setClasses([])
    setSelected(null)
    setRoster([])
    setRosterError(null)
    setRosterLoading(false)
    setReload(old => old + 1)
  }
  const refreshRoster = () => {
    setRosterLoading(true)
    setRosterError(null)
    setRoster([])
    setRosterReload(old => old + 1)
  }

  return (
    <div className="teacher-workspace">
      <div className="teacher-workspace-header">
        <div>
          <div className="teacher-eyebrow"><GraduationCap size={14} /> Teaching workspace <span>/</span> Classes</div>
          <h1>Assigned classes</h1>
          <p>Review your assigned classes and their enrolled students. Class assignments and enrollment changes are managed by administrators.</p>
        </div>
        <div className="teacher-header-actions">
          <button type="button" className="teacher-outline-btn" disabled={listLoading} onClick={refreshClasses}><RefreshCw size={15} /> Refresh classes</button>
          <Link to="/subjects" className="teacher-primary-btn"><BookOpen size={15} /> Manage subjects</Link>
        </div>
      </div>
      <div className="teacher-grid teacher-grid-main">
        <section className="teacher-panel">
          <div className="teacher-panel-heading">
            <div>
              <h2><GraduationCap size={16} /> Your classes</h2>
              <p>{listLoading ? 'Loading assignments…' : listError ? 'Assignments unavailable' : classes.length + ' assigned ' + (classes.length === 1 ? 'class' : 'classes')}</p>
            </div>
          </div>
          {listLoading ? <div className="teacher-empty" role="status"><div className="spinner" /><span>Loading classes…</span></div>
            : listError ? <div role="alert" className="teacher-empty"><p>Could not load assigned classes.</p><button className="teacher-outline-btn" onClick={refreshClasses}>Retry classes</button></div>
            : !classes.length ? <EmptyState icon={GraduationCap} title="No assigned classes" message="An administrator must assign one of your subjects to a class before it appears here." />
            : <div className="teacher-subject-list">
              {classes.map(cls => (
                <button key={cls.id} type="button"
                  className="teacher-outline-btn"
                  style={{ width: '100%', justifyContent: 'space-between', textAlign: 'left', padding: '12px', borderRadius: 8, gap: 10, color: 'var(--text-main)', background: selected?.id === cls.id ? 'var(--primary-subtle)' : 'var(--bg-card)' }}
                  aria-pressed={selected?.id === cls.id} onClick={() => chooseClass(cls)}>
                  <div style={{ display: 'grid', gap: 4 }}>
                    <strong>{cls.name}</strong>
                    <small>{[cls.gradeLevel, cls.academicYear].filter(Boolean).join(' · ') || 'Academic level not specified'}</small>
                  </div>
                  {selected?.id === cls.id ? <CheckCircle2 size={15} /> : <ChevronRight size={15} />}
                </button>
              ))}
            </div>}
        </section>
        <section className="teacher-panel" aria-label="Class roster">
          <div className="teacher-panel-heading">
            <div>
              <h2><Users size={16} /> {selected ? selected.name + ' roster' : 'Class roster'}</h2>
              <p>{selected && !rosterLoading && !rosterError ? roster.length + ' enrolled ' + (roster.length === 1 ? 'student' : 'students') : 'Choose an assigned class to view enrollment.'}</p>
            </div>
            {selected && <button className="teacher-outline-btn" type="button" disabled={rosterLoading} onClick={refreshRoster}><RefreshCw size={14} /> Refresh roster</button>}
          </div>
          {!selected ? <EmptyState icon={Users} title="Select a class" message="Student rosters are shown only for your assigned classes." />
            : rosterLoading ? <div className="teacher-empty" role="status"><div className="spinner" /><span>Loading roster…</span></div>
            : rosterError ? <div className="teacher-empty" role="alert"><p>{rosterError}</p><button className="teacher-outline-btn" onClick={refreshRoster}>Retry roster</button></div>
            : !roster.length ? <EmptyState icon={Users} title="No enrolled students" message="This class currently has no student enrollments. An administrator can enroll learners." />
            : <div className="teacher-exam-list" aria-label="Enrolled students">
              {roster.map(student => (
                <div className="teacher-exam-row" key={student.id}>
                  <span className="teacher-exam-icon"><Users size={15} /></span>
                  <div>
                    <strong>{student.fullName || 'Name unavailable'}</strong>
                    <small>Enrolled {enrollmentDate(student.enrolledAt)}</small>
                  </div>
                  <span className="teacher-status">{student.isActive === true ? 'Active' : student.isActive === false ? 'Inactive' : 'Status unavailable'}</span>
                </div>
              ))}
            </div>}
        </section>
      </div>
    </div>
  )
}
