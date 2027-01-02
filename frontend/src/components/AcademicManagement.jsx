import { useEffect, useState } from 'react'
import { BookOpen, GraduationCap, Plus, UserPlus } from 'lucide-react'
import toast from 'react-hot-toast'
import api, { createClass, enrollStudent, getClasses } from '../services/apiService'

const emptyClass = { name: '', gradeLevel: '', academicYear: '' }
const emptySubject = { name: '', description: '', classId: '', teacherId: '' }
const emptyEnrollment = { classId: '', studentId: '' }
const fieldsStyle = { display: 'grid', gap: 12, gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 180px), 1fr))', alignItems: 'end' }
const labelStyle = { display: 'grid', gap: 5, fontSize: 12, fontWeight: 600, minWidth: 0 }

async function getRoleUsers(role) {
  const users = []
  let page = 0
  let totalPages = 1
  do {
    const response = await api.get('/api/users', { params: { role, page, size: 100, sort: 'id' } })
    users.push(...(response.data || []))
    totalPages = response.page?.totalPages ?? 1
    page++
  } while (page < totalPages)
  return users.filter(user => user.isActive !== false)
}

export default function AcademicManagement({ isAdmin, onSubjectCreated }) {
  const [classes, setClasses] = useState([])
  const [teachers, setTeachers] = useState([])
  const [students, setStudents] = useState([])
  const [classForm, setClassForm] = useState(emptyClass)
  const [subjectForm, setSubjectForm] = useState(emptySubject)
  const [enrollment, setEnrollment] = useState(emptyEnrollment)
  const [loading, setLoading] = useState(true)
  const [pending, setPending] = useState({})
  const [error, setError] = useState('')
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    async function load() {
      try {
        const [classResponse, teacherUsers, studentUsers] = await Promise.all([
          getClasses(),
          isAdmin ? getRoleUsers('teacher') : Promise.resolve([]),
          isAdmin ? getRoleUsers('student') : Promise.resolve([]),
        ])
        if (active) {
          setClasses(classResponse.data || [])
          setTeachers(teacherUsers)
          setStudents(studentUsers)
          setError('')
        }
      } catch {
        if (active) setError('Could not load classes or users. Retry before creating academic records.')
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [isAdmin, reload])

  const update = (setter, field) => event => setter(previous => ({ ...previous, [field]: event.target.value }))
  const submit = (key, action) => async event => {
    event.preventDefault()
    setPending(previous => ({ ...previous, [key]: true }))
    try {
      await action()
    } catch (failure) {
      const body = failure.response?.data
      const message = failure.response?.status === 409 ? 'This record conflicts with existing data.' : body?.message
      toast.error(message || (!failure.response && failure.message) || 'Could not save this record. Please try again.')
    } finally {
      setPending(previous => ({ ...previous, [key]: false }))
    }
  }
  const classOptions = classes.map(item => <option key={item.id} value={item.id}>{item.name}{item.academicYear ? ' · ' + item.academicYear : ''}</option>)
  const userOptions = users => users.map(item => <option key={item.id} value={item.id}>{item.fullName || item.email} ({item.email})</option>)
  const handleClass = submit('class', async () => {
    if (!classForm.name.trim()) throw new Error('Enter a class name')
    const { data } = await createClass({ name: classForm.name.trim(), gradeLevel: classForm.gradeLevel.trim() || null, academicYear: classForm.academicYear.trim() || null })
    setClasses(previous => [...previous, data])
    setClassForm(emptyClass)
    setSubjectForm(previous => ({ ...previous, classId: String(data.id) }))
    setEnrollment(previous => ({ ...previous, classId: String(data.id) }))
    toast.success('Class created')
  })
  const handleEnrollment = submit('enrollment', async () => {
    await enrollStudent(Number(enrollment.classId), { studentId: Number(enrollment.studentId) })
    setEnrollment(previous => ({ ...previous, studentId: '' }))
    toast.success('Student enrolled')
  })
  const handleSubject = submit('subject', async () => {
    if (!subjectForm.name.trim()) throw new Error('Enter a subject name')
    const { data } = await api.post('/api/subjects', {
      name: subjectForm.name.trim(), description: subjectForm.description.trim() || null,
      classId: subjectForm.classId ? Number(subjectForm.classId) : null,
      ...(isAdmin && { teacherId: subjectForm.teacherId ? Number(subjectForm.teacherId) : null }),
    })
    setSubjectForm(emptySubject)
    onSubjectCreated(data)
    toast.success('Subject created')
  })

  return (
    <section className="teacher-panel" style={{ marginBottom: 20 }}>
      <div className="teacher-panel-heading">
        <div><h2><GraduationCap size={18} /> Academic management</h2><p>Create and organize your curriculum.</p></div>
      </div>
      {loading && <p>Loading academic records…</p>}
      {error && <div role="alert"><p>{error}</p><button className="btn-secondary" onClick={() => { setLoading(true); setReload(value => value + 1) }}>Retry</button></div>}
      {isAdmin && (
        <>
          <form style={{ ...fieldsStyle, marginBottom: 18 }} onSubmit={handleClass}>
            <label style={labelStyle}>Class name<input value={classForm.name} required maxLength={120} placeholder="e.g. MCA Section A" onChange={update(setClassForm, 'name')} /></label>
            <label style={labelStyle}>Grade / level<input value={classForm.gradeLevel} maxLength={30} placeholder="e.g. MCA" onChange={update(setClassForm, 'gradeLevel')} /></label>
            <label style={labelStyle}>Academic year<input value={classForm.academicYear} maxLength={30} placeholder="e.g. 2026–27" onChange={update(setClassForm, 'academicYear')} /></label>
            <button className="btn-primary" disabled={pending.class || loading || !!error}><Plus size={16} /> {pending.class ? 'Creating…' : 'Create class'}</button>
          </form>
          <form style={{ ...fieldsStyle, marginBottom: 18, paddingTop: 18, borderTop: '1px solid var(--border)' }} onSubmit={handleEnrollment}>
            <label style={labelStyle}>Enrollment class<select required value={enrollment.classId} onChange={update(setEnrollment, 'classId')}><option value="">Select class</option>{classOptions}</select></label>
            <label style={labelStyle}>Student<select required value={enrollment.studentId} onChange={update(setEnrollment, 'studentId')}><option value="">{students.length ? 'Select student' : 'No active students yet'}</option>{userOptions(students)}</select></label>
            <button className="btn-primary" disabled={pending.enrollment || loading || !!error || !classes.length || !students.length}><UserPlus size={16} /> {pending.enrollment ? 'Enrolling…' : 'Enroll student'}</button>
          </form>
        </>
      )}
      <form style={{ ...fieldsStyle, ...(isAdmin && { paddingTop: 18, borderTop: '1px solid var(--border)' }) }} onSubmit={handleSubject}>
        <label style={labelStyle}>Subject name<input required maxLength={160} value={subjectForm.name} placeholder="e.g. Data Structures" onChange={update(setSubjectForm, 'name')} /></label>
        <label style={labelStyle}>Description<input maxLength={2000} value={subjectForm.description} placeholder="What students will learn" onChange={update(setSubjectForm, 'description')} /></label>
        <label style={labelStyle}>Subject class<select value={subjectForm.classId} onChange={update(setSubjectForm, 'classId')}><option value="">General catalog</option>{classOptions}</select></label>
        {isAdmin && <label style={labelStyle}>Assign teacher<select required value={subjectForm.teacherId} onChange={update(setSubjectForm, 'teacherId')}><option value="">{teachers.length ? 'Select teacher' : 'No active teachers yet'}</option>{userOptions(teachers)}</select></label>}
        <button className="btn-primary" disabled={pending.subject || loading || !!error || (isAdmin && !teachers.length)}><BookOpen size={16} /> {pending.subject ? 'Creating…' : 'Create subject'}</button>
      </form>
      {isAdmin && !loading && !error && (!teachers.length || !students.length) && <p style={{ color: 'var(--text-muted)', fontSize: 12, marginTop: 12 }}>Create teacher and student accounts in User Management to assign classes and subjects.</p>}
    </section>
  )
}
