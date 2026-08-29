import { useEffect, useState } from 'react'
import api from '../../services/apiService'
import { GraduationCap, Search, Mail, Phone } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import RoleTag from '../../components/ui/RoleTag'

export default function ManageTeachers() {
  const [teachers, setTeachers] = useState([])
  const [search, setSearch]     = useState('')
  const [loading, setLoading]   = useState(true)

  useEffect(() => {
    api.get('/api/users?role=teacher')
      .then(r => setTeachers(r.data || []))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  const filtered = teachers.filter(t =>
    !search || t.fullName?.toLowerCase().includes(search.toLowerCase()) || t.email?.toLowerCase().includes(search.toLowerCase())
  )

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading teachers…</p></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><GraduationCap size={24} /> Teachers</h1>
          <p className="page-subtitle">Manage teaching staff and subject assignments.</p>
        </div>
      </div>

      <div style={{ position: 'relative', marginBottom: '20px', maxWidth: '400px' }}>
        <Search size={15} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-subtle)' }} />
        <input className="form-input" placeholder="Search teachers…" value={search}
          onChange={e => setSearch(e.target.value)} style={{ paddingLeft: '36px' }} />
      </div>

      {filtered.length === 0 ? (
        <EmptyState icon={GraduationCap} title="No teachers found" message={search ? 'No teachers match your search.' : 'Teachers will appear here once registered.'} />
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: '16px' }}>
          {filtered.map(t => (
            <div key={t.id} className="card">
              <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '12px' }}>
                <div style={{ width: '44px', height: '44px', borderRadius: '50%', background: 'rgba(5,150,105,0.15)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '18px', fontWeight: 700, color: '#059669' }}>
                  {(t.fullName || t.email || '?')[0].toUpperCase()}
                </div>
                <div>
                  <div style={{ fontWeight: 700, fontSize: '15px', color: 'var(--text-main)' }}>{t.fullName || '—'}</div>
                  <RoleTag role={t.role} />
                </div>
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px', color: 'var(--text-muted)' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}><Mail size={13} /> {t.email}</div>
                {t.phone && <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}><Phone size={13} /> {t.phone}</div>}
              </div>
              <div style={{ marginTop: '12px', paddingTop: '12px', borderTop: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span className={`status-badge ${t.isActive ? 'success' : 'danger'}`}>{t.isActive ? 'Active' : 'Inactive'}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
