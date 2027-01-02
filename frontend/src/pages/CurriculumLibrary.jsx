import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, ArrowRight, BookOpen, ChevronLeft, ChevronRight, Search, Sparkles } from 'lucide-react'
import api from '../services/apiService'
import { useAuth } from '../context/auth-context'
import { useEducationProfile } from '../components/ui/useEducationProfile'
import { ChapterCompletion, ChapterPracticeAssessment, ChapterStatus } from '../components/ui/ChapterProgress'
import { useCurriculumProgress } from '../components/ui/useCurriculumProgress'
import CurriculumRecommendations from '../components/ui/CurriculumRecommendations'
import './curriculum.css'

const PAGE_SIZE = 48
const GRADES = Array.from({ length: 12 }, (_, index) => index + 1)

function TextList({ items }) {
  if (!Array.isArray(items) || !items.length) return <p className="curriculum-muted">No material available yet.</p>
  return <ul className="curriculum-list">{items.map((item, index) => <li key={index}>{typeof item === 'string' ? item : item.text || item.title || item.concept || item.content || item.explanation || ''}</li>)}</ul>
}

function ChapterPractice({ items, answers }) {
  if (!Array.isArray(items) || !items.length) return <p className="curriculum-muted">Practice questions are not available for this chapter yet.</p>
  return <div className="curriculum-practice">{items.map((item, index) => {
    const question = typeof item === 'string' ? item : item.question || item.prompt || item.text
    const answer = (typeof item === 'object' ? item.answer || item.explanation || item.solution : null) || answers?.[index]
    if (!question) return null
    return <article key={index}>
      <p><strong>{index + 1}.</strong> {question}</p>
      {answer && <details><summary>Reveal explanation</summary><p>{answer}</p></details>}
    </article>
  })}</div>
}

const STAGES = { UNDERGRADUATE: 'Undergraduate', POSTGRADUATE: 'Postgraduate' }
const COURSES = { BCA: 'BCA', BSC_CS: 'BSc Computer Science', MCA: 'MCA', MSC_CS: 'MSc Computer Science' }
const COURSE_STAGE = { BCA: 'UNDERGRADUATE', BSC_CS: 'UNDERGRADUATE', MCA: 'POSTGRADUATE', MSC_CS: 'POSTGRADUATE' }
function chapterLevel(chapter) {
  return chapter.grade ? `Grade ${chapter.grade}` : STAGES[chapter.stage] || 'Higher education'
}
function profileCourse(profile) {
  const normalized = (profile?.courseName || '').toUpperCase().replace(/[^A-Z0-9]/g, '')
  return ({ BCA: 'BCA',  BSCCS: 'BSC_CS', BSCCOMPUTERSCIENCE: 'BSC_CS', MCA: 'MCA',  MSCCS: 'MSC_CS', MSCCOMPUTERSCIENCE: 'MSC_CS' })[normalized] || ''
}
function ChapterDetail({ chapterId }) {
  const { userRole } = useAuth()
  const progress = useCurriculumProgress(userRole === 'student')
  const record = progress.records.find(item => item.chapterId === chapterId)
  const [chapter, setChapter] = useState(null)
  const [error, setError] = useState(false)
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    let active = true
    api.get(`/api/curriculum/${encodeURIComponent(chapterId)}`)
      .then(({ data }) => { if (active) { setChapter(data); setError(false) } })
      .catch(() => { if (active) setError(true) })
    return () => { active = false }
  }, [chapterId, retry])

  return <div className="curriculum-page">
    <Link to="/curriculum" className="curriculum-back"><ArrowLeft size={17} /> Back to study library</Link>
    {error ? <div className="curriculum-state" role="alert">
      <h2>Chapter could not be loaded</h2>
      <p>It may be unavailable. Try again or return to the library.</p>
      <button className="btn-primary" onClick={() => { setError(false); setRetry(value => value + 1) }}>Try again</button>
    </div> : !chapter ? <div className="curriculum-state" role="status">Loading chapter…</div> : <>
      <header className="curriculum-hero">
        <div className="curriculum-eyebrow"><BookOpen size={17} /> {chapterLevel(chapter)} · {chapter.subject}</div>
        <h1>{chapter.title}</h1><p>{chapter.summary}</p>
        {chapter.grade == null && <p>{chapter.courses?.map(course => COURSES[course] || course).join(' · ')} · Starter study material</p>}
        <div className="curriculum-hero-actions">
          <Link className="btn-primary" to={`/assistant?curriculumId=${encodeURIComponent(chapter.id)}`}><Sparkles size={17} /> Ask AI about this chapter</Link>
          <Link className="btn-outline" to={`/doubts?curriculumId=${encodeURIComponent(chapter.id)}`}>Ask a doubt</Link>
        </div>
      </header>
      {userRole === "student" && <ChapterCompletion chapterId={chapterId} record={record} {...progress} />}
      <div className="curriculum-detail-grid">
        <section className="curriculum-panel">
          <h2>Study notes</h2>
          {typeof chapter.notes === 'string' && chapter.notes.trim() ? <p className="curriculum-note-text">{chapter.notes}</p> : <TextList items={chapter.notes} />}
        </section>
        <section className="curriculum-panel">
          <h2>Key concepts</h2><TextList items={chapter.concepts} />
        </section>
      </div>
      <section className="curriculum-panel">
        <h2>Practice questions</h2><p className="curriculum-muted">Practice independently; reveal an explanation where one is provided.</p>
        <ChapterPractice items={chapter.practice} answers={chapter.practiceAnswers} />
        {userRole === 'student' && Array.isArray(chapter.practice) && chapter.practice.length > 0 && <ChapterPracticeAssessment chapterId={chapterId} questions={chapter.practice.map(item => typeof item === 'string' ? item : item.question || item.prompt || item.text)} record={record} progress={progress} />}
      </section>
    </>}
  </div>
}

function LibraryIndex() {
  const { userRole } = useAuth()
  const education = useEducationProfile(userRole === 'student')
  const progress = useCurriculumProgress(userRole === 'student')
  const [levelOverride, setLevelOverride] = useState(null)
  const defaultGrade = education.profile?.grade ? String(education.profile.grade) : ''
  const defaultStage = STAGES[education.profile?.educationLevel] ? education.profile.educationLevel : ''
  const level = levelOverride ?? (defaultGrade || defaultStage)
  const grade = GRADES.includes(Number(level)) ? level : ''
  const stage = STAGES[level] ? level : ''
  const [courseOverride, setCourseOverride] = useState(null)
  const defaultCourse = profileCourse(education.profile)
  const course = stage ? courseOverride ?? (COURSE_STAGE[defaultCourse] === stage ? defaultCourse : '') : ''
  const [subject, setSubject] = useState('')
  const [searchInput, setSearchInput] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [subjects, setSubjects] = useState([])
  const [filtersError, setFiltersError] = useState(false)
  const [results, setResults] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    api.get('/api/curriculum/filters')
      .then(({ data }) => { if (active) { setSubjects(Array.isArray(data.subjects) ? data.subjects : []); setFiltersError(false) } })
      .catch(() => { if (active) setFiltersError(true) })
    return () => { active = false }
  }, [retry])

  useEffect(() => {
    if (education.loading) return
    let active = true
    const params = { page, size: PAGE_SIZE }
    if (grade) params.grade = Number(grade)
    if (stage) params.stage = stage
    if (course) params.course = course
    if (subject) params.subject = subject
    if (query) params.q = query
    api.get('/api/curriculum', { params })
      .then(({ data, page: metadata }) => {
        // The API client unwraps Spring's paginated content into data and
        // retains pagination metadata on the response itself.
        const normalized = Array.isArray(data)
          ? { ...metadata, content: data }
          : data
        if (!Array.isArray(normalized?.content)) throw new Error('Invalid curriculum response')
        if (active) { setResults(normalized); setError(false) }
      })
      .catch(() => { if (active) setError(true) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [grade, stage, course, subject, query, page, retry, education.loading])

  const reset = () => {
    if (grade || stage || subject || query || page > 0) setLoading(true)
    setLevelOverride(''); setCourseOverride(''); setSubject(''); setSearchInput(''); setQuery(''); setPage(0)
  }
  const chapters = Array.isArray(results?.content) ? results.content : []
  const pageCount = Math.max(1, results?.totalPages || 1)
  return <div className="curriculum-page">
    <header className="curriculum-hero">
      <div className="curriculum-eyebrow"><BookOpen size={18} /> Study library</div>
      <h1>Learn the essentials.</h1>
      <p>Explore foundational Grades 1–12 and a growing collection of undergraduate and postgraduate computer science starter topics, with original notes and practice for adult learners.</p>
    </header>
    <form className={`curriculum-controls ${stage ? 'has-course' : ''}`} onSubmit={event => {
      event.preventDefault()
      if (query !== searchInput.trim() || page !== 0) setLoading(true)
      setQuery(searchInput.trim()); setPage(0)
    }}>
      <label className="curriculum-search"><span>Search chapters or concepts</span><div><Search size={19} /><input value={searchInput} onChange={event => setSearchInput(event.target.value)} maxLength={200} placeholder="e.g. fractions, photosynthesis…" /></div></label>
      <label><span>Grade or study level</span><select aria-label="Grade" value={level} onChange={event => { setLevelOverride(event.target.value); setCourseOverride(''); setPage(0); setLoading(true) }}><option value="">All levels</option>{GRADES.map(value => <option key={value} value={value}>Grade {value}</option>)}{Object.entries(STAGES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>
      {stage && <label><span>Course</span><select value={course} onChange={event => { setCourseOverride(event.target.value); setPage(0); setLoading(true) }}><option value="">All courses at this level</option>{Object.entries(COURSES).filter(([value]) => COURSE_STAGE[value] === stage).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>}
      <label><span>Subject</span><select value={subject} onChange={event => { setSubject(event.target.value); setPage(0); setLoading(true) }}><option value="">All subjects</option>{subjects.map(value => <option key={value} value={value}>{value}</option>)}</select></label>
      <button type="submit" className="btn-primary">Search</button>
      <button type="button" className="btn-outline" onClick={reset}>Clear</button>
    </form>
    {userRole === "student" && defaultGrade && <p className="curriculum-muted">Your saved Grade {defaultGrade} is the default. You can choose any other grade for revision. <Link className="curriculum-back" to="/profile">Change profile</Link></p>}
    {stage && <p className="curriculum-muted">Higher education coverage is a starter collection, not a complete degree program.</p>}
    {userRole === 'student' && !education.loading && <CurriculumRecommendations grade={grade || undefined} subject={subject || undefined} stage={stage || undefined} course={course || undefined} />}
    {userRole === 'student' && progress.error && <p role="alert" className="curriculum-muted">Chapter progress could not be loaded. <button type="button" className="btn-outline" onClick={progress.reload}>Reload progress</button></p>}
    {filtersError && <p className="curriculum-muted" role="alert">Subject filters could not be loaded. You can still search chapters.</p>}
    <div className="curriculum-results-heading">
      <h2>Chapters</h2><span aria-live="polite">{loading ? 'Loading…' : error ? 'Unavailable' : `${results?.totalElements ?? chapters.length} results`}</span>
    </div>
    {loading ? <div className="curriculum-state" role="status"><div className="spinner" /> Loading study materials…</div> : error ? <div className="curriculum-state" role="alert">
      <h2>Study library is temporarily unavailable</h2><p>Try loading the materials again.</p><button className="btn-primary" onClick={() => { setLoading(true); setRetry(value => value + 1) }}>Try again</button>
    </div> : chapters.length === 0 ? <div className="curriculum-state"><BookOpen size={32} /><h2>No matching chapters</h2><p>Try another keyword, grade or subject.</p><button onClick={reset} className="btn-outline">Clear filters</button></div> :
      <div className="curriculum-grid">{chapters.map(chapter => <Link className="curriculum-card" key={chapter.id} to={`/curriculum/${encodeURIComponent(chapter.id)}`}>
        <div className="curriculum-card-meta"><span>{chapterLevel(chapter)}</span><span>{chapter.subject}</span></div>
        <h3>{chapter.title}</h3>
        {userRole === 'student' && !progress.loading && !progress.error && <ChapterStatus record={progress.records.find(record => record.chapterId === chapter.id)} />}
        {chapter.summary && <p>{chapter.summary}</p>}
        {Array.isArray(chapter.concepts) && chapter.concepts.length > 0 && <small>{chapter.concepts.length} key concepts</small>}
        <span className="curriculum-card-link">Study chapter <ArrowRight size={16} /></span>
      </Link>)}</div>}
    {!loading && !error && pageCount > 1 && <nav className="curriculum-pagination" aria-label="Chapter pages">
      <button className="btn-outline" disabled={page === 0} onClick={() => { setLoading(true); setPage(n => n - 1) }}><ChevronLeft size={17} /> Previous</button>
      <span>Page {page + 1} of {pageCount}</span><button className="btn-outline" disabled={page + 1 >= pageCount} onClick={() => { setLoading(true); setPage(n => n + 1) }}>Next <ChevronRight size={17} /></button>
    </nav>}
  </div>
}

export default function CurriculumLibrary() {
  const { chapterId } = useParams()
  return chapterId ? <ChapterDetail key={chapterId} chapterId={chapterId} /> : <LibraryIndex />
}
