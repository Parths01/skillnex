import { useEffect, useState } from 'react'
import { GraduationCap, Save, UserCircle } from 'lucide-react'
import { Link } from 'react-router-dom'
import api from '../../services/apiService'
import { educationLabel } from '../../components/ui/useEducationProfile'
import '../curriculum.css'
import './student-profile.css'

const LEVELS = [
  { value: 'SCHOOL', label: 'School (Grades 1–10)' },
  { value: 'JUNIOR_COLLEGE', label: 'Junior college (Grades 11–12)' },
  { value: 'UNDERGRADUATE', label: 'Graduation / Undergraduate' },
  { value: 'POSTGRADUATE', label: 'Postgraduate' },
  { value: 'OTHER', label: 'Other course' },
]
const EMPTY = { educationLevel: '', grade: '', courseName: '', studyYear: '' }
function formFrom(data) {
  return {
    educationLevel: data?.educationLevel || '',
    grade: data?.grade == null ? '' : String(data.grade),
    courseName: data?.courseName || '',
    studyYear: data?.studyYear == null ? '' : String(data.studyYear),
  }
}

export default function StudentProfile() {
  const [form, setForm] = useState(EMPTY)
  const [saved, setSaved] = useState(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState(false)
  const [saving, setSaving] = useState(false)
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const school = form.educationLevel === 'SCHOOL'
  const junior = form.educationLevel === 'JUNIOR_COLLEGE'
  const advanced = ['UNDERGRADUATE', 'POSTGRADUATE', 'OTHER'].includes(form.educationLevel)

  useEffect(() => {
    let active = true
    api.get('/api/auth/me/education')
      .then(({ data }) => { if (active) { setForm(formFrom(data)); setSaved(data); setLoadError(false) } })
      .catch(() => { if (active) setLoadError(true) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [retry])

  const update = patch => {
    setForm(current => ({ ...current, ...patch }))
    setStatus(''); setError('')
  }

  const save = async event => {
    event.preventDefault()
    setStatus(''); setError('')
    if (!LEVELS.some(level => level.value === form.educationLevel)) return setError('Select your education level.')
    const grade = Number(form.grade)
    if ((school && !(grade >= 1 && grade <= 10 && Number.isInteger(grade))) || (junior && ![11, 12].includes(grade))) return setError('Select a grade for your education level.')
    if (advanced && (!form.courseName.trim() || form.courseName.trim().length > 120)) return setError('Enter a course name up to 120 characters.')
    if (advanced && form.studyYear && (!Number.isInteger(Number(form.studyYear)) || Number(form.studyYear) < 1 || Number(form.studyYear) > 8)) return setError('Select a study year from 1–8.')
    const payload = {
      educationLevel: form.educationLevel,
      grade: school || junior ? grade : null,
      courseName: advanced ? form.courseName.trim() : null,
      studyYear: advanced && form.studyYear ? Number(form.studyYear) : null,
    }
    setSaving(true)
    try {
      const { data } = await api.put('/api/auth/me/education', payload)
      setForm(formFrom(data)); setSaved(data)
      setStatus('Education profile saved. Study tools will use this level by default.')
    } catch {
      setError('Could not save your education profile. Please try again.')
    } finally { setSaving(false) }
  }

  return <div className="curriculum-page student-profile">
    <header className="curriculum-hero">
      <div className="curriculum-eyebrow"><UserCircle size={18} /> Account / Profile</div>
      <h1>Your education profile</h1>
      <p>Choose your current learning level so Skillnex can tailor study explanations. School and junior-college options are for eligible adult learners revising those levels.</p>
    </header>
    {loading ? <div className="curriculum-state" role="status">Loading education profile…</div>
      : loadError ? <div className="curriculum-state" role="alert"><h2>Profile unavailable</h2><p>Try loading your education profile again.</p><button className="btn-primary" onClick={() => { setLoading(true); setRetry(value => value + 1) }}>Try again</button></div>
      : <div className="student-profile-grid">
        <section className="curriculum-panel">
          <h2>Learning level</h2>
          <form className="student-profile-form" onSubmit={save}>
            <label><span>Education level *</span><select required value={form.educationLevel} onChange={event => update({ educationLevel: event.target.value, grade: '', courseName: '', studyYear: '' })}><option value="">Select a level</option>{LEVELS.map(level => <option key={level.value} value={level.value}>{level.label}</option>)}</select></label>
            {(school || junior) && <label><span>Grade *</span><select required value={form.grade} onChange={event => update({ grade: event.target.value })}><option value="">Select grade</option>{(school ? Array.from({ length: 10 }, (_, index) => index + 1) : [11, 12]).map(grade => <option key={grade} value={grade}>Grade {grade}</option>)}</select></label>}
            {advanced && <>
              <label><span>Course name *</span><input required maxLength={120} value={form.courseName} placeholder="e.g. BSc Computer Science, MCA" onChange={event => update({ courseName: event.target.value })} /><small>Enter only the academic course name, not your student ID or personal records.</small></label>
              <label><span>Study year (optional)</span><select value={form.studyYear} onChange={event => update({ studyYear: event.target.value })}><option value="">Not specified</option>{Array.from({ length: 8 }, (_, index) => index + 1).map(year => <option key={year} value={year}>Year {year}</option>)}</select></label>
            </>}
            {error && <p className="student-profile-message error" role="alert">{error}</p>}
            {status && <p className="student-profile-message success" role="status">{status}</p>}
            <button className="btn-primary" type="submit" disabled={saving}><Save size={17} /> {saving ? 'Saving…' : 'Save education profile'}</button>
          </form>
        </section>
        <aside className="curriculum-panel student-profile-summary">
          <GraduationCap size={27} /><h2>Current study context</h2>
          <strong>{educationLabel(saved) || 'Not set yet'}</strong>
          <p>AI study tools use your saved education level. Selecting a chapter in the study library overrides the level for that chapter. You can always browse other grades for adult revision.</p>
          <Link className="btn-outline" to="/curriculum">Browse study library</Link>
        </aside>
      </div>}
  </div>
}
