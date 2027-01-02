import { useEffect, useRef, useState } from 'react'
import { CalendarDays, ChevronLeft, ChevronRight, Megaphone, RefreshCw, Send, XCircle } from 'lucide-react'
import { useAuth } from '../context/auth-context'
import { getAnnouncementClasses, getClassAnnouncements, publishClassAnnouncement, withdrawClassAnnouncement } from '../services/classAnnouncementsApi'
import './class-announcements.css'

const PAGE_SIZE = 20
const EMPTY_DRAFT = { classId: '', title: '', body: '', dueDate: '' }
const formatDate = value => value ? new Date(`${value}T00:00:00+05:30`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Asia/Kolkata' }) : ''
const formatTimestamp = value => value ? new Date(value).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Kolkata' }) : ''
const todayIST = () => {
  const parts = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date())
  const get = type => parts.find(part => part.type === type)?.value
  return `${get('year')}-${get('month')}-${get('day')}`
}
function maxDueDate() {
  const date = new Date(`${todayIST()}T00:00:00Z`)
  date.setUTCDate(date.getUTCDate() + 365)
  return date.toISOString().slice(0, 10)
}
function deadlineLabel(notice) {
  if (notice.withdrawnAt) return 'Withdrawn'
  if (notice.deadlineStatus === 'DUE_TODAY') return 'Due today'
  if (notice.deadlineStatus === 'PAST_DUE') return 'Due date passed'
  if (notice.deadlineStatus === 'UPCOMING') {
    return Number.isFinite(notice.daysUntilDue) ? `Due in ${notice.daysUntilDue} day${notice.daysUntilDue === 1 ? '' : 's'}` : 'Upcoming deadline'
  }
  return null
}

export default function ClassAnnouncements() {
  const { user, userRole } = useAuth()
  if (!user?.id) return <div className="page-loading" role="status">Loading account…</div>
  return <AnnouncementsWorkspace key={user.id} teacher={(userRole || user.role) === 'teacher'} />
}

function AnnouncementsWorkspace({ teacher }) {
  const [classes, setClasses] = useState([])
  const [classesLoading, setClassesLoading] = useState(true)
  const [classesError, setClassesError] = useState(false)
  const [filter, setFilter] = useState('')
  const [page, setPage] = useState(0)
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [reload, setReload] = useState(0)
  const [draft, setDraft] = useState(EMPTY_DRAFT)
  const [showDraft, setShowDraft] = useState(false)
  const [saving, setSaving] = useState(false)
  const [status, setStatus] = useState('')
  const [actionError, setActionError] = useState('')
  const [withdrawingId, setWithdrawingId] = useState(null)
  const requestRef = useRef(null)
  const savingRef = useRef(false)
  const withdrawingRef = useRef(false)

  useEffect(() => {
    let active = true
    getAnnouncementClasses().then(items => {
      if (active) { setClasses(items); setClassesError(false) }
    }).catch(() => { if (active) { setClasses([]); setClassesError(true) } })
      .finally(() => { if (active) setClassesLoading(false) })
    return () => { active = false }
  }, [reload])

  useEffect(() => {
    let active = true
    getClassAnnouncements({ classId: filter, page, size: PAGE_SIZE })
      .then(data => { if (active) { setResult(data); setError(false) } })
      .catch(() => { if (active) { setError(true); setResult(null) } })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [filter, page, reload])

  const notices = result?.content || []
  const pageCount = Math.max(1, result?.totalPages || 1)
  const refresh = () => { setLoading(true); setClassesLoading(true); setReload(value => value + 1) }
  const update = patch => {
    setDraft(old => ({ ...old, ...patch }))
    setActionError(''); setStatus('')
  }
  const publish = async event => {
    event.preventDefault()
    if (!teacher || savingRef.current) return
    setStatus(''); setActionError('')
    const payload = { classId: Number(draft.classId), title: draft.title.trim(), body: draft.body.trim(), dueDate: draft.dueDate || null }
    if (!classes.some(item => Number(item.id) === payload.classId) || !payload.title || !payload.body || payload.title.length > 120 || payload.body.length > 2000) {
      setActionError('Choose an assigned class and enter a title and message.'); return
    }
    if (draft.dueDate && (draft.dueDate < todayIST() || draft.dueDate > maxDueDate())) {
      setActionError('Choose a deadline between today and the next 365 days (IST).'); return
    }
    const fingerprint = JSON.stringify(payload)
    if (!requestRef.current || requestRef.current.fingerprint !== fingerprint) {
      if (!globalThis.crypto?.randomUUID) { setActionError('A secure browser is required to publish notices.'); return }
      requestRef.current = { fingerprint, requestId: globalThis.crypto.randomUUID() }
    }
    savingRef.current = true; setSaving(true)
    try {
      await publishClassAnnouncement({ ...payload, requestId: requestRef.current.requestId })
      requestRef.current = null
      setDraft(EMPTY_DRAFT); setShowDraft(false)
      setStatus('Announcement published in the class feed.')
      setFilter(String(payload.classId)); setPage(0); refresh()
    } catch (err) {
      setActionError(err.response?.status === 403 ? 'You no longer have access to this class.' : 'Could not confirm publication. Retry without changing the draft to avoid a duplicate.')
    } finally { savingRef.current = false; setSaving(false) }
  }
  const withdraw = async notice => {
    if (!teacher || !notice.canWithdraw || withdrawingRef.current) return
    if (!window.confirm(`Withdraw “${notice.title}” from the class feed? Learners will no longer see it.`)) return
    withdrawingRef.current = true; setWithdrawingId(notice.id); setActionError(''); setStatus('')
    try {
      await withdrawClassAnnouncement(notice.id)
      setStatus('Announcement withdrawn from the class feed.'); refresh()
    } catch {
      setActionError('Could not withdraw this announcement. Refresh the feed and try again.')
    } finally { withdrawingRef.current = false; setWithdrawingId(null) }
  }

  return <div className="announcements-page">
    <header className="announcements-hero">
      <div className="announcements-title">
        <span><Megaphone size={18} /> Class updates</span>
        <h1>Announcements & deadlines</h1>
        <p>{teacher ? 'Share updates and learning deadlines with your assigned classes.' : 'Keep up with announcements and upcoming deadlines from your enrolled classes.'} Updates appear here in Skillnex; no email or SMS is sent.</p>
      </div>
      {teacher && <button type="button" className="btn-primary" disabled={classesLoading || classesError || classes.length === 0} onClick={() => { setShowDraft(value => !value); setActionError(''); setStatus('') }}>{showDraft ? 'Close draft' : 'New announcement'}</button>}
    </header>

    {classesError && <p className="announcements-error" role="alert">Could not load your classes. Refresh to try again.</p>}
    {!classesLoading && !classesError && classes.length === 0 && <p className="announcements-notice">{teacher ? 'No assigned classes yet. An administrator must assign your teaching subjects to a class before you can publish.' : 'You are not enrolled in a class yet. Announcements will appear here after enrollment.'}</p>}
    {status && <p className="announcements-success" role="status">{status}</p>}
    {actionError && <p className="announcements-error" role="alert">{actionError}</p>}

    {teacher && showDraft && <section className="announcements-panel">
      <h2>Publish a class announcement</h2>
      <form className="announcements-form" onSubmit={publish}>
        <div className="announcement-field"><label htmlFor="announcement-publish-class">Class *</label><select id="announcement-publish-class" value={draft.classId} onChange={event => update({ classId: event.target.value })} required><option value="">Select assigned class</option>{classes.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
        <div className="announcement-field"><label htmlFor="announcement-publish-title">Title *</label><input id="announcement-publish-title" required maxLength={120} value={draft.title} onChange={event => update({ title: event.target.value })} placeholder="e.g. Revision session this Friday" /></div>
        <div className="announcement-field announcement-body-field"><label htmlFor="announcement-publish-message">Message *</label><textarea id="announcement-publish-message" rows={5} required maxLength={2000} value={draft.body} onChange={event => update({ body: event.target.value })} placeholder="Write a class-level academic update. Keep personal learner details private." /></div>
        <div className="announcement-field"><label htmlFor="announcement-publish-due-date">Due date (optional, IST)</label><input id="announcement-publish-due-date" type="date" aria-describedby="announcement-deadline-help" min={todayIST()} max={maxDueDate()} value={draft.dueDate} onChange={event => update({ dueDate: event.target.value })} /><small id="announcement-deadline-help">Deadline states appear on the announcement; no reminders are sent externally.</small></div>
        <button type="submit" className="btn-primary" disabled={saving || classesLoading || classesError}><Send size={16} />{saving ? 'Publishing…' : 'Publish announcement'}</button>
      </form>
    </section>}

    <section className="announcements-panel">
      <div className="announcements-toolbar">
        <div><h2>Class feed</h2><p aria-live="polite">{loading ? 'Loading…' : error ? 'Unavailable' : `${result?.totalElements ?? notices.length} announcements`}</p></div>
        <label>Class<select aria-label="Filter announcements by class" value={filter} onChange={event => { setLoading(true); setFilter(event.target.value); setPage(0) }}><option value="">All accessible classes</option>{classes.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
        <button className="btn-outline" type="button" onClick={refresh} disabled={loading} aria-label="Refresh announcements"><RefreshCw size={16} /> Refresh</button>
      </div>
      {loading ? <div className="announcements-empty" role="status">Loading class announcements…</div> : error ? <div className="announcements-empty" role="alert"><h3>Announcements are unavailable</h3><p>Try loading the feed again.</p><button className="btn-outline" onClick={refresh}>Try again</button></div>
        : notices.length === 0 ? <div className="announcements-empty"><Megaphone size={32} /><h3>No announcements yet</h3><p>Class announcements and deadlines will appear here when published.</p></div>
        : <div className="announcements-list">{notices.map(notice => {
          const label = deadlineLabel(notice)
          return <article className="announcement-item" key={notice.id}>
            <div className="announcement-meta"><span className="announcement-class">{notice.className || 'Class'}</span><time dateTime={notice.publishedAt}>{formatTimestamp(notice.publishedAt)} IST</time>{label && <span className={`announcement-status ${notice.withdrawnAt ? 'withdrawn' : notice.deadlineStatus.toLowerCase().replace('_', '-')}`}>{label}</span>}</div>
            <h3>{notice.title}</h3><p className="announcement-message">{notice.body}</p>
            {notice.dueDate && <div className="announcement-deadline"><CalendarDays size={16} /><span>Due date: <time dateTime={notice.dueDate}>{formatDate(notice.dueDate)}</time> (IST)</span></div>}
            {teacher && notice.canWithdraw && <button type="button" className="btn-outline announcement-withdraw" disabled={withdrawingId !== null} onClick={() => withdraw(notice)}><XCircle size={15} /> {withdrawingId === notice.id ? 'Withdrawing…' : 'Withdraw announcement'}</button>}
          </article>
        })}</div>}
      {!loading && !error && pageCount > 1 && <nav className="announcements-pagination" aria-label="Announcement pages"><button className="btn-outline" disabled={page === 0} onClick={() => { setLoading(true); setPage(n => n - 1) }}><ChevronLeft size={16} /> Previous</button><span>Page {page + 1} of {pageCount}</span><button className="btn-outline" disabled={page + 1 >= pageCount} onClick={() => { setLoading(true); setPage(n => n + 1) }}>Next <ChevronRight size={16} /></button></nav>}
    </section>
  </div>
}
