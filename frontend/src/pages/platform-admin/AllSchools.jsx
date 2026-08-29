import { useEffect, useState } from 'react'
import { getSchools, registerSchool } from '../../services/apiService'
import { Building2, Plus, Search, Globe, Phone, Mail, CheckCircle2 } from 'lucide-react'
import toast from 'react-hot-toast'
import { useAuth } from '../../context/AuthContext'

export default function AllSchools() {
  const { user } = useAuth()
  const [schools, setSchools] = useState([])
  const [search, setSearch]   = useState('')
  const [showForm, setShowForm] = useState(false)
  const [form, setForm]       = useState({ name: '', email: '', address: '', phone: '' })
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    getSchools()
      .then(r => setSchools(r.data || []))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      const { data } = await registerSchool({ ...form, adminId: user?.id })
      setSchools(prev => [...prev, data])
      setForm({ name: '', email: '', address: '', phone: '' })
      setShowForm(false)
      toast.success('School registered!')
    } catch {
      toast.error('Failed to register school')
    } finally {
      setSubmitting(false)
    }
  }

  const filtered = schools.filter(s =>
    !search || s.name?.toLowerCase().includes(search.toLowerCase()) || s.email?.toLowerCase().includes(search.toLowerCase())
  )

  if (loading) return <div className="page-loading"><div className="spinner" /></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><Building2 size={24} /> All Schools</h1>
          <p className="page-subtitle">Platform-wide school registry. {schools.length} institutions registered.</p>
        </div>
        <button className="btn-primary" onClick={() => setShowForm(s => !s)}>
          <Plus size={16} /> {showForm ? 'Cancel' : 'Add School'}
        </button>
      </div>

      {/* Register Form */}
      {showForm && (
        <div className="card" style={{ marginBottom: '24px', maxWidth: '600px' }}>
          <h3 style={{ fontWeight: 700, marginBottom: '16px' }}>Register New School</h3>
          <form onSubmit={handleCreate}>
            <div className="form-group"><label>School Name *</label>
              <input className="form-input" required value={form.name} placeholder="e.g. Sunrise International School"
                onChange={e => setForm(f => ({ ...f, name: e.target.value }))} />
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
              <div className="form-group"><label>Email *</label>
                <input type="email" className="form-input" required value={form.email}
                  onChange={e => setForm(f => ({ ...f, email: e.target.value }))} />
              </div>
              <div className="form-group"><label>Phone</label>
                <input className="form-input" value={form.phone}
                  onChange={e => setForm(f => ({ ...f, phone: e.target.value }))} />
              </div>
            </div>
            <div className="form-group"><label>Address</label>
              <input className="form-input" value={form.address}
                onChange={e => setForm(f => ({ ...f, address: e.target.value }))} />
            </div>
            <button type="submit" className="btn-primary" disabled={submitting}>
              <CheckCircle2 size={15} /> {submitting ? 'Registering…' : 'Register School'}
            </button>
          </form>
        </div>
      )}

      <div style={{ position: 'relative', marginBottom: '20px', maxWidth: '400px' }}>
        <Search size={15} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-subtle)' }} />
        <input className="form-input" placeholder="Search schools…" value={search}
          onChange={e => setSearch(e.target.value)} style={{ paddingLeft: '36px' }} />
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '16px' }}>
        {filtered.map(s => (
          <div key={s.id} className="card">
            <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '12px' }}>
              <div style={{ width: '44px', height: '44px', borderRadius: 'var(--radius-md)', background: 'rgba(67,56,202,0.12)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                <Building2 size={22} color="#4338CA" />
              </div>
              <div>
                <div style={{ fontWeight: 700, fontSize: '15px' }}>{s.name}</div>
                <span className={`status-badge ${s.isActive ? 'success' : 'warning'}`}>{s.isActive ? 'Active' : 'Inactive'}</span>
              </div>
            </div>
            <div style={{ fontSize: '13px', color: 'var(--text-muted)', display: 'flex', flexDirection: 'column', gap: '4px' }}>
              <div style={{ display: 'flex', gap: '6px', alignItems: 'center' }}><Mail size={12} /> {s.email}</div>
              {s.phone && <div style={{ display: 'flex', gap: '6px', alignItems: 'center' }}><Phone size={12} /> {s.phone}</div>}
              {s.address && <div style={{ display: 'flex', gap: '6px', alignItems: 'center' }}><Globe size={12} /> {s.address}</div>}
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
