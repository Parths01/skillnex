import { useEffect, useState } from 'react'
import api from '../../services/apiService'
import { Users, Search, Filter } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import RoleTag from '../../components/ui/RoleTag'

const ROLES = ['all', 'student_self', 'student_school', 'teacher', 'school_admin', 'platform_admin']

export default function AllUsers() {
  const [users, setUsers]     = useState([])
  const [search, setSearch]   = useState('')
  const [roleFilter, setRoleFilter] = useState('all')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api.get('/api/users')
      .then(r => setUsers(r.data || []))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  const filtered = users.filter(u => {
    const matchRole   = roleFilter === 'all' || u.role === roleFilter
    const matchSearch = !search || u.fullName?.toLowerCase().includes(search.toLowerCase()) || u.email?.toLowerCase().includes(search.toLowerCase())
    return matchRole && matchSearch
  })

  if (loading) return <div className="page-loading"><div className="spinner" /></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><Users size={24} /> All Users</h1>
          <p className="page-subtitle">Platform-wide user management. {users.length} users registered.</p>
        </div>
      </div>

      {/* Filters */}
      <div style={{ display: 'flex', gap: '10px', marginBottom: '16px', flexWrap: 'wrap' }}>
        {ROLES.map(r => (
          <button key={r} className={roleFilter === r ? 'btn-primary' : 'btn-secondary'} style={{ padding: '6px 14px', fontSize: '12px' }} onClick={() => setRoleFilter(r)}>
            {r === 'all' ? 'All Roles' : r.replace(/_/g, ' ')}
          </button>
        ))}
      </div>

      <div style={{ position: 'relative', marginBottom: '20px', maxWidth: '400px' }}>
        <Search size={15} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-subtle)' }} />
        <input className="form-input" placeholder="Search users…" value={search}
          onChange={e => setSearch(e.target.value)} style={{ paddingLeft: '36px' }} />
      </div>

      <div style={{ marginBottom: '12px', fontSize: '13px', color: 'var(--text-muted)' }}>
        Showing {filtered.length} of {users.length} users
      </div>

      {filtered.length === 0 ? (
        <EmptyState icon={Users} title="No users found" message="Try adjusting the filter or search term." />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr><th>Name</th><th>Email</th><th>Role</th><th>Phone</th><th>Status</th></tr>
            </thead>
            <tbody>
              {filtered.map(u => (
                <tr key={u.id}>
                  <td>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                      <div style={{ width: '30px', height: '30px', borderRadius: '50%', background: 'var(--primary-subtle)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '12px', fontWeight: 700, color: 'var(--primary)' }}>
                        {(u.fullName || u.email || '?')[0].toUpperCase()}
                      </div>
                      <span style={{ fontWeight: 600 }}>{u.fullName || '—'}</span>
                    </div>
                  </td>
                  <td style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{u.email}</td>
                  <td><RoleTag role={u.role} /></td>
                  <td style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{u.phone || '—'}</td>
                  <td><span className={`status-badge ${u.isActive ? 'success' : 'danger'}`}>{u.isActive ? 'Active' : 'Inactive'}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
