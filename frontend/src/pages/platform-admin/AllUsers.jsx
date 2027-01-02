import { useEffect, useState } from 'react'
import api from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import {
  CheckCircle2, Filter, Mail, Search, ShieldCheck, UserPlus, Users, XCircle, RefreshCw, ChevronLeft, ChevronRight
} from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'
import RoleTag from '../../components/ui/RoleTag'
import toast from 'react-hot-toast'

const ROLES = ['all', 'student', 'teacher', 'admin']
const PAGE_SIZE = 25
const emptyForm = () => ({ fullName: '', email: '', password: '', role: 'teacher', ageConfirmed: false })
const emptyDirectory = { rows: [], total: null, pages: 0, loading: true, error: false }

export default function AllUsers() {
  const { user: currentUser } = useAuth()
  const [updatingId, setUpdatingId] = useState(null)
  const [directory, setDirectory] = useState(emptyDirectory)
  const [summary, setSummary] = useState({ data: null, loading: true, error: false })
  const [search, setSearch] = useState('')
  const [query, setQuery] = useState('')
  const [roleFilter, setRoleFilter] = useState('all')
  const [statusFilter, setStatusFilter] = useState('all')
  const [page, setPage] = useState(0)
  const [generation, setGeneration] = useState(0)
  const [showForm, setShowForm] = useState(false)
  const [creating, setCreating] = useState(false)
  const [form, setForm] = useState(emptyForm)

  useEffect(() => {
    let alive = true
    api.get('/api/users', { params: { query, role: roleFilter, status: statusFilter, page, size: PAGE_SIZE, sort: 'id,desc' } })
      .then(response => {
        if (!alive) return
        const rows = response.data || []
        setDirectory({ rows, total: response.page?.totalElements ?? rows.length, pages: response.page?.totalPages ?? (rows.length ? 1 : 0), loading: false, error: false })
      })
      .catch(() => {
        if (alive) setDirectory({ ...emptyDirectory, loading: false, error: true })
      })
    return () => { alive = false }
  }, [query, roleFilter, statusFilter, page, generation])

  useEffect(() => {
    let alive = true
    api.get('/api/users/summary')
      .then(response => { if (alive) setSummary({ data: response.data, loading: false, error: false }) })
      .catch(() => { if (alive) setSummary({ data: null, loading: false, error: true }) })
    return () => { alive = false }
  }, [generation])

  const refresh = () => {
    setDirectory(emptyDirectory)
    setSummary({ data: null, loading: true, error: false })
    setGeneration(value => value + 1)
  }

  const handleCreate = async (event) => {
    event.preventDefault()
    if (!form.ageConfirmed) {
      toast.error('Confirm that this person is at least 18 years old.')
      return
    }
    // Administrator creation is a distinct privilege grant, never a default.
    if (form.role === 'admin' && !window.confirm('Create another administrator? This role can manage all accounts, classes and platform data.')) return
    setCreating(true)
    try {
      await api.post('/api/users', form)
      setForm(emptyForm())
      setShowForm(false)
      setPage(0)
      setSearch('')
      setQuery('')
      setRoleFilter('all')
      setStatusFilter('all')
      refresh()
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
    const nextActive = !account.isActive
    const label = account.fullName || account.email || 'this account'
    if (!window.confirm(`${nextActive ? 'Re-enable' : 'Deactivate'} ${label}?${nextActive ? ' The account will regain role-based access.' : ' The account will lose access.'}`)) return
    setUpdatingId(account.id)
    try {
      await api.put(`/api/users/${account.id}`, { isActive: nextActive })
      // Never show an outdated global count or out-of-filter row after a status change.
      if (directory.rows.length === 1 && page > 0 && statusFilter !== 'all') setPage(value => value - 1)
      refresh()
      toast.success(nextActive ? 'Account re-enabled' : 'Account deactivated')
    } catch (error) {
      toast.error(error.response?.data?.message || 'Could not update account status')
    } finally { setUpdatingId(null) }
  }

  const handleSearch = event => {
    event.preventDefault()
    const trimmed = search.trim()
    if (trimmed === query && page === 0) return
    setDirectory(emptyDirectory)
    setPage(0)
    setQuery(trimmed)
  }
  const changeRole = role => {
    if (role === roleFilter) return
    setDirectory(emptyDirectory)
    setPage(0)
    setRoleFilter(role)
  }
  const changeStatus = event => {
    if (event.target.value === statusFilter) return
    setDirectory(emptyDirectory)
    setPage(0)
    setStatusFilter(event.target.value)
  }
  const changePage = nextPage => {
    setDirectory(emptyDirectory)
    setPage(nextPage)
  }

  const counts = summary.data
  const filtered = directory.rows

  return (
    <div className="users-page">
      <div className="users-header">
        <div>
          <div className="users-eyebrow"><ShieldCheck size={14} /> Administration <span>/</span> Directory</div>
          <h1 className="page-title">All Users</h1>
          <p className="page-subtitle">Manage access for adult learner and staff accounts. Search and filters apply to the entire directory.</p>
        </div>
        <div style={{display:'flex',gap:8,flexWrap:'wrap'}}>
          <button className="btn-secondary" onClick={refresh} disabled={directory.loading || creating || updatingId !== null}><RefreshCw size={14}/> Refresh</button>
          <button className="btn-primary users-add-btn" disabled={creating} onClick={() => { setForm(emptyForm()); setShowForm(value => !value) }}><UserPlus size={16} /> {showForm ? 'Cancel' : 'Add user'}</button>
        </div>
      </div>

      {showForm && <section className="users-directory-panel" style={{ padding: '1.25rem', marginBottom: '1rem' }}>
        <h2>Create account</h2>
        <form onSubmit={handleCreate} className="form-group">
          <label>Full name<input className="form-input" required maxLength={100} value={form.fullName} onChange={e => setForm({...form, fullName:e.target.value})} /></label>
          <label>Email<input className="form-input" type="email" required maxLength={254} value={form.email} onChange={e => setForm({...form, email:e.target.value})} /></label>
          <label>Initial password<input className="form-input" type="password" required minLength={8} maxLength={72} autoComplete="new-password" value={form.password} onChange={e => setForm({...form, password:e.target.value})} /></label>
          <label>Role<select className="form-input" value={form.role} onChange={e => setForm({...form, role:e.target.value})}>{ROLES.slice(1).map(role => <option key={role} value={role}>{role}</option>)}</select></label>
          {form.role === 'admin' && <p role="status">Administrators can manage access and class setup for every account. Grant this role only to trusted staff.</p>}
          <label className="adult-confirmation">
            <input type="checkbox" required checked={form.ageConfirmed} onChange={e => setForm(f => ({ ...f, ageConfirmed: e.target.checked }))} />
            <span>I confirm this person is 18 years of age or older.</span>
          </label>
          <button className="btn-primary" disabled={creating}>{creating ? 'Creating…' : 'Create account'}</button>
        </form>
      </section>}

      {summary.loading && <p role="status">Loading account totals…</p>}
      {summary.error && <p role="alert">Account totals are unavailable. Refresh to retry.</p>}
      {counts && <div className="users-summary-grid">
        {[
          { label: 'Total users', value: counts.total, note: 'All platform accounts', icon: Users, tone: 'blue' },
          { label: 'Active users', value: counts.active, note: `${counts.inactive} disabled`, icon: CheckCircle2, tone: 'green' },
          { label: 'Students', value: counts.students, note: 'Learner accounts', icon: Users, tone: 'purple' },
          { label: 'Teachers', value: counts.teachers, note: `${counts.admins} administrator${counts.admins === 1 ? '' : 's'}`, icon: ShieldCheck, tone: 'orange' },
        ].map(stat => {
          const Icon = stat.icon
          return <div className="users-summary-card" key={stat.label}>
            <div className={`users-summary-icon ${stat.tone}`}><Icon size={18} /></div>
            <div><span>{stat.label}</span><strong>{stat.value.toLocaleString()}</strong><small>{stat.note}</small></div>
          </div>
        })}
      </div>}

      <section className="users-directory-panel">
        <div className="users-directory-heading">
          <div><h2><Users size={17} /> User directory</h2><p>{directory.total == null ? 'Account directory' : directory.total === 0 ? '0 matching accounts' : `Showing ${page * PAGE_SIZE + 1}–${page * PAGE_SIZE + filtered.length} of ${directory.total} matching accounts`}</p></div>
          <span className="users-secure-badge"><ShieldCheck size={13} /> Admin access</span>
        </div>

        <div className="users-toolbar">
          <form className="users-search" onSubmit={handleSearch}>
            <Search size={16} />
            <input aria-label="Search user directory" maxLength={254} placeholder="Search by name or email…" value={search} onChange={event => setSearch(event.target.value)} />
            <button className="teacher-outline-btn" type="submit">Search</button>
          </form>
          <div className="users-filter-label"><Filter size={14} /> Role</div>
          <div className="users-role-filters">
            {ROLES.map(role => <button key={role} aria-pressed={roleFilter === role} className={roleFilter === role ? 'active' : ''} onClick={() => changeRole(role)}>
              {role === 'all' ? 'All roles' : `${role.charAt(0).toUpperCase()}${role.slice(1)}s`}
            </button>)}
          </div>
          <select aria-label="Account status filter" className="users-status-select" value={statusFilter} onChange={changeStatus}>
            <option value="all">All statuses</option>
            <option value="active">Active only</option>
            <option value="inactive">Inactive only</option>
          </select>
        </div>

        {directory.loading ? <div className="page-loading"><div className="spinner" /><p role="status">Loading user directory…</p></div>
          : directory.error ? <div role="alert" style={{padding:16}}><p>Could not load the user directory. No results are being displayed.</p><button className="btn-secondary" onClick={refresh}>Retry directory</button></div>
          : filtered.length === 0 ? <EmptyState icon={Users} title="No users found" message="Try adjusting the search or filters." /> : (
          <div className="users-table-wrap">
            <table className="users-table">
              <thead><tr><th>User</th><th>Role</th><th>Email</th><th>Account status</th><th>Action</th></tr></thead>
              <tbody>{filtered.map(user => {
                const initials = (user.fullName || user.email || '?').split(' ').map(part => part[0]).slice(0, 2).join('').toUpperCase()
                const isActive = user.isActive === true
                return <tr key={user.id}>
                  <td><div className="users-identity"><div className="users-avatar">{initials}</div><div><strong>{user.fullName || 'Unnamed user'}</strong><span>ID #{user.id}</span></div></div></td>
                  <td><RoleTag role={user.role} /></td>
                  <td><div className="users-contact"><span><Mail size={13} /> {user.email}</span></div></td>
                  <td><span className={`users-status ${isActive ? 'active' : 'inactive'}`}>{isActive ? <CheckCircle2 size={13} /> : <XCircle size={13} />} {isActive ? 'Active' : 'Suspended'}</span></td>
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
        {!directory.loading && !directory.error && (directory.pages > 1 || page > 0) && <nav aria-label="User directory pages" style={{display:'flex',gap:12,alignItems:'center',justifyContent:'flex-end',padding:16}}>
          <button className="btn-secondary" disabled={page === 0 || updatingId !== null} onClick={() => changePage(page - 1)}><ChevronLeft size={15}/> Previous</button>
          <span>Page {page + 1} of {Math.max(directory.pages,1)}</span>
          <button className="btn-secondary" disabled={page + 1 >= directory.pages || updatingId !== null} onClick={() => changePage(page + 1)}>Next <ChevronRight size={15}/></button>
        </nav>}
      </section>
    </div>
  )
}
