import { useCallback, useEffect, useState } from 'react'
import { BookOpen, CheckCircle2, ChevronLeft, ChevronRight, FileText, ShieldCheck, X } from 'lucide-react'
import { Link } from 'react-router-dom'
import api from '../../services/apiService'
import './material-publications.css'

const SIZE = 24
const BASE = '/api/material-publications'
const formatLabel = format => format === 'PDF_TEXT' ? 'Extracted PDF text' : 'Study note'
const dateLabel = value => {
  const date = value ? new Date(value) : null
  return date && !Number.isNaN(date.getTime()) ? new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date) : ''
}
function pageData(response) {
  const data = Array.isArray(response.data) ? response.data : response.data?.content
  if (!Array.isArray(data)) throw new Error('Unexpected materials response')
  const meta = response.page || response.data
  return { items: data, pages: Number.isInteger(meta?.totalPages) ? meta.totalPages : 1 }
}
function errorText(error, teacher) {
  if ([403, 404].includes(error?.response?.status)) return teacher
    ? 'You no longer have access to this material. Refresh the list.'
    : 'That material is no longer available to you. Refresh the list.'
  if (error?.response?.status === 409) return 'The private draft changed. Close and review the latest version before publishing.'
  return 'The request could not be confirmed. Refresh to check the latest state before trying again.'
}

export default function MaterialPublicationWorkspace({ mode }) {
  const teacher = mode === 'teacher'
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [list, setList] = useState({ items: [], pages: 0, loading: true, error: false })
  const [selection, setSelection] = useState(null)
  const [review, setReview] = useState(null)
  const [detailError, setDetailError] = useState('')
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailRevision, setDetailRevision] = useState(0)
  const [confirmation, setConfirmation] = useState(false)
  const [withdraw, setWithdraw] = useState(false)
  const [busy, setBusy] = useState(false)
  const [status, setStatus] = useState('')
  const [uncertain, setUncertain] = useState(false)

  const endpoint = `${BASE}/${mode}`
  const reload = useCallback(() => {
    setList({ items: [], pages: 0, loading: true, error: false })
    setRevision(value => value + 1)
  }, [])

  useEffect(() => {
    let active = true
    api.get(endpoint, { params: { page, size: SIZE } })
      .then(response => {
        if (active) setList({ ...pageData(response), loading: false, error: false })
      })
      .catch(() => {
        if (active) setList({ items: [], pages: 0, loading: false, error: true })
      })
    return () => { active = false }
  }, [endpoint, page, revision])

  useEffect(() => {
    if (selection == null) return
    let active = true
    api.get(`${endpoint}/${encodeURIComponent(selection)}`)
      .then(({ data }) => {
        if (data?.materialId !== selection || typeof data.content !== 'string') throw new Error('Unexpected review response')
        if (active) { setReview(data); setDetailError(''); setUncertain(false) }
      })
      .catch(error => {
        if (active) { setReview(null); setDetailError(errorText(error, teacher)); setUncertain(false) }
      })
      .finally(() => { if (active) setDetailLoading(false) })
    return () => { active = false }
  }, [endpoint, selection, detailRevision, teacher])

  // Recheck enrollment and publication status when a learner returns to the
  // page; a previously downloaded/read copy cannot be remotely recalled.
  useEffect(() => {
    if (teacher) return
    const check = () => {
      if (selection != null) {
        setReview(null); setDetailLoading(true); setDetailRevision(value => value + 1)
      }
      reload()
    }
    window.addEventListener('focus', check)
    return () => window.removeEventListener('focus', check)
  }, [teacher, selection, reload])

  const open = id => {
    setConfirmation(false); setWithdraw(false); setDetailError(''); setReview(null); setStatus(''); setUncertain(false)
    setSelection(id); setDetailLoading(true); setDetailRevision(value => value + 1)
  }
  const close = () => {
    setSelection(null); setReview(null); setDetailError(''); setConfirmation(false); setWithdraw(false); setUncertain(false)
  }
  const changePage = value => {
    close(); setPage(value); setList({ items: [], pages: 0, loading: true, error: false })
  }
  const publish = async () => {
    if (!review || !review.reviewDigest || !confirmation || busy || uncertain) return
    setBusy(true); setStatus(''); setDetailError('')
    try {
      const { data } = await api.put(`${endpoint}/${encodeURIComponent(review.materialId)}`, { reviewDigest: review.reviewDigest, confirmed: true })
      if (data?.materialId !== review.materialId || data.publishedMatchesDraft !== true || !data.publishedAt) throw new Error('Unconfirmed publication')
      setReview(data); setConfirmation(false); setStatus('Published to enrolled students.'); reload()
    } catch (error) {
      setDetailError(errorText(error, true)); setConfirmation(false); setUncertain(true)
    } finally { setBusy(false) }
  }
  const unpublish = async () => {
    if (!review || !withdraw || busy || uncertain) return
    setBusy(true); setStatus(''); setDetailError('')
    try {
      await api.delete(`${endpoint}/${encodeURIComponent(review.materialId)}`)
      setReview(previous => ({ ...previous, publishedAt: null, publishedTitle: null, publishedMatchesDraft: false }))
      setWithdraw(false); setStatus('Publication withdrawn. Students cannot open it again.'); reload()
    } catch (error) { setDetailError(errorText(error, true)); setUncertain(true) }
    finally { setBusy(false) }
  }

  return <main className="publication-page">
    <header className="publication-hero">
      <div className="publication-eyebrow"><BookOpen size={16} aria-hidden="true" /> {teacher ? 'Teaching workspace' : 'Assigned learning'}</div>
      <h1>{teacher ? 'Publish study materials' : 'Class study materials'}</h1>
      <p>{teacher
        ? 'Review and share a fixed copy of your private study material with enrolled students. Private drafts are never published automatically.'
        : 'Open reviewed notes and extracted PDF text shared by your teachers for classes you are enrolled in.'}</p>
      <div className="publication-actions">
        <Link className="btn-outline" to="/subjects">{teacher ? 'Manage private drafts' : 'Browse my subjects'}</Link>
        <button type="button" className="btn-outline" disabled={busy} onClick={() => { close(); reload() }}>Refresh materials</button>
      </div>
    </header>
    <div className="publication-policy"><ShieldCheck size={19} aria-hidden="true" /><p>{teacher
      ? 'Only original or authorized learning material intended for the named class should be shared. Remove confidential information and review for accuracy. Private and published material are not sent to Gemini.'
      : 'Class materials are shared only with enrolled learners. They are not part of the AI knowledge base. Withdrawn materials are no longer available from this library.'}</p></div>
    {list.loading ? <p role="status">Loading materials…</p> : list.error ? <div className="publication-panel" role="alert"><p>Materials could not be loaded.</p><button className="btn-outline" onClick={reload}>Retry list</button></div> :
      <>
        {list.items.length === 0 ? <div className="publication-panel"><h2>{teacher ? 'No eligible drafts on this page' : 'No published materials on this page'}</h2><p>{teacher ? 'Create a PDF or private note in one of your assigned class subjects first. Standalone subjects cannot publish to a class.' : 'When a teacher publishes learning material for your class, it will appear here.'}</p>{page > 0 && <button className="btn-outline" onClick={() => changePage(page - 1)}>Previous page</button>}</div> :
          <section className="publication-list" aria-label="Materials">
            {list.items.map(item => <article className="publication-card" key={item.materialId}>
              <div className="publication-meta"><FileText size={18} aria-hidden="true" /><span>{item.className} · {item.subjectName}</span></div>
              <h2>{item.title}</h2>
              <p>{formatLabel(item.format)}{item.publishedAt ? ` · Published ${dateLabel(item.publishedAt)}` : ' · Private draft'}</p>
              {teacher && item.publishedTitle && item.publishedTitle !== item.title && <p>Published title: {item.publishedTitle}</p>}
              <button type="button" className="btn-primary" disabled={busy} onClick={() => open(item.materialId)}>{teacher ? 'Review material' : 'Read material'}</button>
            </article>)}
          </section>}
        {list.pages > 1 && <nav className="publication-actions" aria-label="Material pages">
          <button className="btn-outline" disabled={page === 0 || busy} onClick={() => changePage(page - 1)}><ChevronLeft size={16} /> Previous</button>
          <span>Page {page + 1} of {list.pages}</span>
          <button className="btn-outline" disabled={page + 1 >= list.pages || busy} onClick={() => changePage(page + 1)}>Next <ChevronRight size={16} /></button>
        </nav>}
      </>}
    {selection != null && <section className="publication-panel publication-detail" aria-label={teacher ? 'Review publication' : 'Published material preview'}>
      <div className="publication-detail-header"><h2>{review?.title || (teacher ? 'Review draft' : 'Read class material')}</h2><button type="button" className="btn-outline" disabled={busy} onClick={close} aria-label="Close material"><X size={17} /> Close</button></div>
      {detailLoading ? <p role="status">Loading material…</p> : <>
        {detailError && <div role="alert"><p>{detailError}</p><button type="button" className="btn-outline" disabled={busy} onClick={() => open(selection)}>Reload material</button></div>}
        {review && <><p>{review.className} · {review.subjectName} · {formatLabel(review.format)}</p>
          <pre className="publication-text">{review.content}</pre>
          {teacher && <div className="publication-review">
            <p>{review.publishedMatchesDraft ? 'The reviewed draft is currently published.' : review.publishedAt ? 'The class can still see an earlier approved copy. Review the current private draft before replacing it.' : 'This draft is not published.'}</p>
            {!review.publishedMatchesDraft && <>
              <label className="publication-confirm"><input type="checkbox" checked={confirmation} disabled={busy || uncertain} onChange={event => setConfirmation(event.target.checked)} />
                <span>I reviewed this exact text and authorize sharing it with enrolled students in <strong>{review.className}</strong>. It contains no confidential or unauthorized material.</span></label>
              <button className="btn-primary" disabled={!confirmation || busy || uncertain} onClick={publish}>{review.publishedAt ? 'Publish reviewed update' : 'Publish reviewed material'}</button>
            </>}
            {review.publishedAt && <div className="publication-withdraw">
              {withdraw ? <><p>Withdraw this publication? Students will no longer be able to open it. This will not delete your private draft or recall copies already read.</p><div className="publication-actions"><button className="btn-outline" disabled={busy || uncertain} onClick={unpublish}>Confirm withdrawal</button><button className="btn-outline" disabled={busy} onClick={() => setWithdraw(false)}>Cancel withdrawal</button></div></> :
                <button className="btn-outline" disabled={busy || uncertain} onClick={() => setWithdraw(true)}>Unpublish</button>}
            </div>}
          </div>}
        </>}
      </>}
      {status && <p role="status" className="publication-success"><CheckCircle2 size={17} aria-hidden="true" /> {status}</p>}
    </section>}
  </main>
}
