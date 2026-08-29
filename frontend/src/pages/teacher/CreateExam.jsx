import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { getSubjects } from '../../services/apiService'
import api from '../../services/apiService'
import { ClipboardList, Plus, Trash2, CheckCircle2, Shield, Clock } from 'lucide-react'
import toast from 'react-hot-toast'

export default function CreateExam() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading]   = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [form, setForm] = useState({
    title: '', description: '', subjectId: '',
    durationMinutes: 60, totalMarks: 100,
    isProctored: true, status: 'active',
    scheduledAt: '',
  })

  useEffect(() => {
    getSubjects()
      .then(r => setSubjects((r.data || []).filter(s => s.teacherId === user?.id)))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!form.subjectId) return toast.error('Please select a subject.')
    setSubmitting(true)
    try {
      await api.post('/api/exams', { ...form, createdBy: user?.id, subjectId: parseInt(form.subjectId) })
      toast.success('Exam created successfully!')
      navigate('/exams')
    } catch {
      toast.error('Failed to create exam.')
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return <div className="page-loading"><div className="spinner" /></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><ClipboardList size={24} /> Create Exam</h1>
          <p className="page-subtitle">Schedule a new proctored or standard assessment.</p>
        </div>
      </div>

      <div style={{ maxWidth: '700px', margin: '0 auto' }}>
        <form onSubmit={handleSubmit} className="card">
          <div className="form-group">
            <label>Exam Title *</label>
            <input className="form-input" required value={form.title} placeholder="e.g. Mathematics Mid-Term Exam"
              onChange={e => setForm(f => ({ ...f, title: e.target.value }))} />
          </div>

          <div className="form-group">
            <label>Description</label>
            <textarea className="form-input" rows={3} value={form.description} style={{ resize: 'vertical' }}
              placeholder="Describe what this exam covers…"
              onChange={e => setForm(f => ({ ...f, description: e.target.value }))} />
          </div>

          <div className="form-group">
            <label>Subject *</label>
            <select className="form-input" required value={form.subjectId}
              onChange={e => setForm(f => ({ ...f, subjectId: e.target.value }))}>
              <option value="">— Select Subject —</option>
              {subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
            <div className="form-group">
              <label>Duration (minutes)</label>
              <input type="number" className="form-input" min={5} max={300} value={form.durationMinutes}
                onChange={e => setForm(f => ({ ...f, durationMinutes: parseInt(e.target.value) }))} />
            </div>
            <div className="form-group">
              <label>Total Marks</label>
              <input type="number" className="form-input" min={1} max={1000} value={form.totalMarks}
                onChange={e => setForm(f => ({ ...f, totalMarks: parseInt(e.target.value) }))} />
            </div>
          </div>

          <div className="form-group">
            <label>Schedule Date & Time (optional)</label>
            <input type="datetime-local" className="form-input" value={form.scheduledAt}
              onChange={e => setForm(f => ({ ...f, scheduledAt: e.target.value }))} />
          </div>

          {/* Proctoring toggle */}
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px', padding: '14px', borderRadius: 'var(--radius-md)', background: form.isProctored ? 'rgba(124,58,237,0.08)' : 'var(--bg-section)', border: '1px solid', borderColor: form.isProctored ? 'rgba(124,58,237,0.3)' : 'var(--border)', marginBottom: '20px', cursor: 'pointer' }}
            onClick={() => setForm(f => ({ ...f, isProctored: !f.isProctored }))}>
            <Shield size={22} color={form.isProctored ? '#7C3AED' : 'var(--text-muted)'} />
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 700, color: 'var(--text-main)', fontSize: '14px' }}>AI Proctoring</div>
              <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
                {form.isProctored ? 'Enabled — Tab switching, face detection, and fullscreen monitoring active.' : 'Disabled — Standard exam without proctoring.'}
              </div>
            </div>
            <div style={{ width: '44px', height: '24px', borderRadius: '12px', background: form.isProctored ? '#7C3AED' : 'var(--border)', position: 'relative', transition: 'background 0.2s' }}>
              <div style={{ position: 'absolute', width: '18px', height: '18px', borderRadius: '50%', background: '#fff', top: '3px', left: form.isProctored ? '23px' : '3px', transition: 'left 0.2s' }} />
            </div>
          </div>

          <button type="submit" className="btn-primary" disabled={submitting} style={{ width: '100%', justifyContent: 'center' }}>
            <CheckCircle2 size={16} /> {submitting ? 'Creating…' : 'Create Exam'}
          </button>
        </form>
      </div>
    </div>
  )
}
