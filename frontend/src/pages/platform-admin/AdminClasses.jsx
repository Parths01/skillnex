import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { BookOpen, GraduationCap, RefreshCw, Search, ShieldCheck, Users } from 'lucide-react'
import api from '../../services/apiService'

const PAGE_SIZE = 25
const initialPage = { rows: [], total: null, pages: 0, loading: true, error: false }
const sameId = (a, b) => String(a) === String(b)

function useClassPage(endpoint, query, page, generation) {
  const [result, setResult] = useState(null)
  const requestKey = `${endpoint || ''}|${query || ''}|${page}|${generation}`
  useEffect(() => {
    if (!endpoint) return
    let alive = true
    api.get(endpoint, { params: { page, size: PAGE_SIZE, ...(query ? {query} : {}) } })
      .then(response => {
        if (!alive) return
        const rows = response.data || []
        setResult({ key: requestKey, rows, total: response.page?.totalElements ?? rows.length, pages: response.page?.totalPages ?? (rows.length ? 1 : 0), loading: false, error: false })
      })
      .catch(() => { if (alive) setResult({ key: requestKey, ...initialPage, loading: false, error: true }) })
    return () => { alive = false }
  }, [endpoint, query, page, generation, requestKey])
  return result?.key === requestKey ? result : initialPage
}

function PageControls({ data, page, onPage, label }) {
  if (data.loading || data.error || (data.pages <= 1 && page === 0)) return null
  return <nav aria-label={label} style={{display:'flex',alignItems:'center',justifyContent:'flex-end',gap:8,padding:'12px 0'}}>
    <button type="button" className="btn-secondary" disabled={page === 0} onClick={() => onPage(page - 1)}>Previous</button>
    <span>Page {page + 1} of {Math.max(data.pages, 1)}</span>
    <button type="button" className="btn-secondary" disabled={page + 1 >= data.pages} onClick={() => onPage(page + 1)}>Next</button>
  </nav>
}

export default function AdminClasses() {
  const [search, setSearch] = useState('')
  const [query, setQuery] = useState('')
  const [classPage, setClassPage] = useState(0)
  const [selected, setSelected] = useState(null)
  const [rosterPage, setRosterPage] = useState(0)
  const [subjectPage, setSubjectPage] = useState(0)
  const [generation, setGeneration] = useState(0)
  const classes = useClassPage('/api/admin/classes', query, classPage, generation)
  const roster = useClassPage(selected ? `/api/admin/classes/${selected.id}/roster` : null, '', rosterPage, generation)
  const subjects = useClassPage(selected ? `/api/admin/classes/${selected.id}/subjects` : null, '', subjectPage, generation)
  const refresh = () => setGeneration(value => value + 1)
  const selectClass = item => { setSelected(item); setRosterPage(0); setSubjectPage(0) }
  const handleSearch = event => { event.preventDefault(); setQuery(search.trim()); setClassPage(0); setSelected(null) }

  return <div className="users-page">
    <div className="users-header">
      <div><div className="users-eyebrow"><ShieldCheck size={14}/> Administration / Classes</div><h1 className="page-title">Class rosters</h1><p className="page-subtitle">Inspect assigned teachers, subjects and enrolled learners. No contact details are shown in classroom rosters.</p></div>
      <div style={{display:'flex',gap:8,flexWrap:'wrap'}}><button className="btn-secondary" disabled={classes.loading || (selected && (roster.loading || subjects.loading))} onClick={refresh}><RefreshCw size={14}/> Refresh</button><Link className="btn-primary" to="/subjects">Set up classes & enrollment</Link></div>
    </div>
    <section className="users-directory-panel" style={{padding:16,marginBottom:16}}>
      <h2><GraduationCap size={18}/> Class directory</h2>
      <form className="users-search" onSubmit={handleSearch} style={{margin:'12px 0'}}>
        <Search size={16}/><input aria-label="Search class name" placeholder="Search class name" maxLength={120} value={search} onChange={event => setSearch(event.target.value)}/>
        <button className="teacher-outline-btn" type="submit">Search</button>
      </form>
      {classes.loading && <p role="status">Loading classes…</p>}
      {classes.error && <div role="alert"><p>Could not load classes.</p><button className="btn-secondary" onClick={refresh}>Retry classes</button></div>}
      {!classes.loading && !classes.error && <>
        <p>{classes.total} matching classes</p>
        {!classes.rows.length ? <p>No matching classes. Create a class from the academic setup page.</p> : <div className="users-table-wrap"><table className="users-table">
          <thead><tr><th scope="col">Class</th><th scope="col">Level / Academic year</th><th scope="col">Enrolled learners</th><th scope="col">Subjects</th><th scope="col">Active teachers</th><th scope="col">Action</th></tr></thead>
          <tbody>{classes.rows.map(item => <tr key={item.id}>
            <td><strong>{item.name}</strong><div>ID #{item.id}</div></td><td>{item.gradeLevel || 'Not set'} / {item.academicYear || 'Not set'}</td>
            <td>{item.enrolledStudents}</td><td>{item.subjects}</td><td>{item.activeTeachers}</td>
            <td><button className="teacher-outline-btn" aria-label={`View roster for ${item.name}`} aria-pressed={selected != null && sameId(selected.id,item.id)} onClick={() => selectClass(item)}>View roster</button></td>
          </tr>)}</tbody>
        </table></div>}
        <PageControls data={classes} page={classPage} onPage={setClassPage} label="Class directory pages"/>
      </>}
    </section>
    {selected && <section className="users-directory-panel" style={{padding:16}}>
      <h2>{selected.name} · class details</h2>
      <div style={{display:'grid',gap:20,gridTemplateColumns:'repeat(auto-fit,minmax(min(100%,360px),1fr))'}}>
        <div>
          <h3><Users size={16}/> Learner roster {roster.total != null && `(${roster.total})`}</h3>
          {roster.loading && <p role="status">Loading learner roster…</p>}
          {roster.error && <div role="alert"><p>Roster unavailable.</p><button className="btn-secondary" onClick={refresh}>Retry roster</button></div>}
          {!roster.loading && !roster.error && (!roster.rows.length ? <p>No enrolled learners.</p> : <div className="users-table-wrap"><table className="users-table"><thead><tr><th scope="col">Learner</th><th scope="col">Status</th></tr></thead><tbody>
            {roster.rows.map(item => <tr key={item.id}><td>{item.fullName || 'Unnamed learner'}<div>ID #{item.id}</div></td><td>{item.isActive ? 'Active' : 'Suspended'}</td></tr>)}</tbody></table></div>)}
          <PageControls data={roster} page={rosterPage} onPage={setRosterPage} label="Learner roster pages"/>
        </div>
        <div>
          <h3><BookOpen size={16}/> Subject assignments {subjects.total != null && `(${subjects.total})`}</h3>
          {subjects.loading && <p role="status">Loading subject assignments…</p>}
          {subjects.error && <div role="alert"><p>Subject assignments unavailable.</p><button className="btn-secondary" onClick={refresh}>Retry subject assignments</button></div>}
          {!subjects.loading && !subjects.error && (!subjects.rows.length ? <p>No assigned subjects.</p> : <div className="users-table-wrap"><table className="users-table"><thead><tr><th scope="col">Subject</th><th scope="col">Teacher</th></tr></thead><tbody>
            {subjects.rows.map(item => <tr key={item.id}><td><Link to={`/subjects/${item.id}`}>{item.name}</Link></td><td>{item.teacherId == null ? 'Unassigned' : <>{item.teacherName || `Teacher #${item.teacherId}`}<div>{item.teacherActive ? 'Active' : 'Suspended'}</div></>}</td></tr>)}</tbody></table></div>)}
          <PageControls data={subjects} page={subjectPage} onPage={setSubjectPage} label="Subject assignment pages"/>
        </div>
      </div>
      <p>Teachers are assigned through their subjects. To create a subject, assign active teaching staff or enroll active learners, use <Link to="/subjects">academic setup</Link>.</p>
    </section>}
  </div>
}
