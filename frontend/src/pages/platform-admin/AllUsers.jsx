import { useEffect, useMemo, useState } from 'react'
import api from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import {
  CheckCircle2, Filter, Mail, Search, ShieldCheck, UserPlus, Users, XCircle
} from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import RoleTag from '../../components/ui/RoleTag'
import toast from 'react-hot-toast'

const ROLES = ['all', 'student', 'teacher', 'admin']

export default function AllUsers() {
  const { user: currentUser } = useAuth()
  const [updatingId, setUpdatingId] = useState(null)
  const [users, setUsers] = useState([])
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('all')
  const [statusFilter, setStatusFilter] = useState('all')
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [creating, setCreating] = useState(false)
  const [form, setForm] = useState({ fullName: '', email: '', password: '', role: 'teacher', ageConfirmed: false })

  useEffect(() => {
    api.get('/api/users')
      .then(response => setUsers(response.data || []))
      .catch(() => toast.error('Could not load user directory'))
      .finally(() => setLoading(false))
  }, [])

  const handleCreate = async (event) => {
    event.preventDefault()
    if (!form.ageConfirmed) {
      toast.error('Confirm that this person is at least 18 years old.')
      return
    }
    setCreating(true)
    try {
      const { data } = await api.post('/api/users', form)
      setUsers(current => [data, ...current])
      setForm({ fullName: '', email: '', password: '', role: 'teacher', ageConfirmed: false })
      setShowForm(false)
      toast.success('Account created')
    } catch (error) {
      toast.error(error.response?.data?.message || 'Could not create user')
    } finally { setCreating(false) }
  }

  const canToggle = account => currentUser?.id != null
    && String(account.id) !== String(currentUser.id)
    && ['student', 'teacher'].includes(account.role)

  const handleToggle = async account => {
    if (!canToggle(account) || updatingId !== null) return
    const nextActive = account.isActive === false
    const label = account.fullName || account.email || 'this account'
    if (!window.confirm(`${nextActive ? 'Re-enable' : 'Deactivate'} ${label}?${nextActive ? ' The account will regain access.' : ' The account will lose access.'}`)) return
    setUpdatingId(account.id)
    try {
      const { data } = await api.put(`/api/users/${account.id}`, { isActive: nextActive })
      setUsers(current => current.map(user => String(user.id) === String(account.id)
        ? { ...user, ...data, isActive: data?.isActive ?? nextActive }
        : user))
      toast.success(nextActive ? 'Account re-enabled' : 'Account deactivated')
    } catch (error) {
      toast.error(error.response?.data?.message || 'Could not update account status')
    } finally {
      setUpdatingId(null)
    }
  }

  const counts = useMemo(() => ({
    total: users.length,
    active: users.filter(user => user.isActive !== false).length,
    inactive: users.filter(user => user.isActive === false).length,
    students: users.filter(user => user.role === 'student').length,
    teachers: users.filter(user => user.role === 'teacher').length,
    admins: users.filter(user => user.role === 'admin').length,
  }), [users])

  const filtered = useMemo(() => users.filter(user => {
    const query = search.trim().toLowerCase()
    const matchesRole = roleFilter === 'all' || user.role === roleFilter
    const matchesStatus = statusFilter === 'all'
      || (statusFilter === 'active' && user.isActive !== false)
      || (statusFilter === 'inactive' && user.isActive === false)
    const matchesSearch = !query
      || user.fullName?.toLowerCase().includes(query)
      || user.email?.toLowerCase().includes(query)
      || user.phone?.toLowerCase().includes(query)
    return matchesRole && matchesStatus && matchesSearch
  }), [users, search, roleFilter, statusFilter])

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading user directory…</p></div>

  return (
    <div className="users-page">
      <div className="users-header">
        <div>
          <div className="users-eyebrow"><ShieldCheck size={14} /> Administration <span>/</span> Directory</div>
          <h1 className="page-title">All Users</h1>
          <p className="page-subtitle">Manage the people and access levels across your learning platform.</p>
        </div>
        <button className="btn-primary users-add-btn" onClick={() => { setForm(current => ({ ...current, ageConfirmed: false })); setShowForm(value => !value) }}><UserPlus size={16} /> {showForm ? 'Cancel' : 'Add user'}</button>
      </div>

      {showForm && <section className="users-directory-panel" style={{ padding: '1.25rem', marginBottom: '1rem' }}>
        <h2>Create account</h2>
        <form onSubmit={handleCreate} className="form-group">
          <label>Full name<input className="form-input" required maxLength={100} value={form.fullName} onChange={e => setForm({...form, fullName:e.target.value})} /></label>
          <label>Email<input className="form-input" type="email" required value={form.email} onChange={e => setForm({...form, email:e.target.value})} /></label>
          <label>Initial password<input className="form-input" type="password" required minLength={8} maxLength={72} autoComplete="new-password" value={form.password} onChange={e => setForm({...form, password:e.target.value})} /></label>
          <label>Role<select className="form-input" value={form.role} onChange={e => setForm({...form, role:e.target.value})}>{ROLES.slice(1).map(role => <option key={role} value={role}>{role}</option>)}</select></label>
          <label className="adult-confirmation">
            <input type="checkbox" required checked={form.ageConfirmed} onChange={e => setForm(f => ({ ...f, ageConfirmed: e.target.checked }))} />
            <span>I confirm this person is 18 years of age or older.</span>
          </label>
          <button className="btn-primary" disabled={creating}>{creating ? 'Creating…' : 'Create account'}</button>
        </form>
      </section>}
      <div className="users-summary-grid">
        {[
          { label: 'Total users', value: counts.total, note: 'All platform accounts', icon: Users, tone: 'blue' },
          { label: 'Active users', value: counts.active, note: 'Currently enabled', icon: CheckCircle2, tone: 'green' },
          { label: 'Students', value: counts.students, note: 'Learner accounts', icon: Users, tone: 'purple' },
          { label: 'Teachers', value: counts.teachers, note: `${counts.admins} admin${counts.admins === 1 ? '' : 's'} · staff accounts`, icon: ShieldCheck, tone: 'orange' },
        ].map(stat => {
          const Icon = stat.icon
          return <div className="users-summary-card" key={stat.label}>
            <div className={`users-summary-icon ${stat.tone}`}><Icon size={18} /></div>
            <div><span>{stat.label}</span><strong>{stat.value.toLocaleString()}</strong><small>{stat.note}</small></div>
          </div>
        })}
      </div>

      <section className="users-directory-panel">
        <div className="users-directory-heading">
          <div><h2><Users size={17} /> User directory</h2><p>{filtered.length} of {users.length} accounts shown</p></div>
          <span className="users-secure-badge"><ShieldCheck size={13} /> Admin access</span>
        </div>

        <div className="users-toolbar">
          <div className="users-search">
            <Search size={16} />
            <input placeholder="Search by name, email, or phone…" value={search} onChange={event => setSearch(event.target.value)} />
          </div>
          <div className="users-filter-label"><Filter size={14} /> Role</div>
          <div className="users-role-filters">
            {ROLES.map(role => <button key={role} className={roleFilter === role ? 'active' : ''} onClick={() => setRoleFilter(role)}>
              {role === 'all' ? 'All roles' : `${role.charAt(0).toUpperCase()}${role.slice(1)}s`}
            </button>)}
          </div>
          <select className="users-status-select" value={statusFilter} onChange={event => setStatusFilter(event.target.value)}>
            <option value="all">All statuses</option>
            <option value="active">Active only</option>
            <option value="inactive">Inactive only</option>
          </select>
        </div>

        {filtered.length === 0 ? <EmptyState icon={Users} title="No users found" message="Try adjusting the search or filters." /> : (
          <div className="users-table-wrap">
            <table className="users-table">
              <thead><tr><th>User</th><th>Role</th><th>Contact</th><th>Account status</th><th>Access</th><th>Action</th></tr></thead>
              <tbody>{filtered.map(user => {
                const initials = (user.fullName || user.email || '?').split(' ').map(part => part[0]).slice(0, 2).join('').toUpperCase()
                const isActive = user.isActive !== false
                return <tr key={user.id}>
                  <td><div className="users-identity"><div className="users-avatar">{initials}</div><div><strong>{user.fullName || 'Unnamed user'}</strong><span>ID #{user.id}</span></div></div></td>
                  <td><RoleTag role={user.role} /></td>
                  <td><div className="users-contact"><span><Mail size={13} /> {user.email}</span>{user.phone && <span>{user.phone}</span>}</div></td>
                  <td><span className={`users-status ${isActive ? 'active' : 'inactive'}`}>{isActive ? <CheckCircle2 size={13} /> : <XCircle size={13} />} {isActive ? 'Active' : 'Inactive'}</span></td>
                  <td><span className="users-access">{isActive ? 'Full access' : 'Suspended'}</span></td>
                  <td>{canToggle(user) ? (
                    <button type="button" className="teacher-outline-btn"
                      aria-label={`${isActive ? 'Deactivate' : 'Re-enable'} ${user.fullName || user.email || 'account'}`}
                      disabled={updatingId !== null} onClick={() => handleToggle(user)}>
                      {updatingId === user.id ? 'Updating…' : isActive ? 'Deactivate' : 'Re-enable'}
                    </button>
                  ) : <span className="users-access">Protected</span>}</td>
                </tr>
              })}</tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}
