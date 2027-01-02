import { useState } from 'react'
import { CheckCircle2, Circle, ClipboardCheck } from 'lucide-react'
import { saveChapterCompletion, saveChapterPractice } from './useCurriculumProgress'

export function ChapterStatus({ record }) {
  const complete = record?.completed === true
  const attempted = (record?.attempts ?? 0) > 0
  return <span className={`curriculum-status ${complete ? 'is-complete' : ''}`}>
    {complete ? <CheckCircle2 size={15} aria-hidden="true" /> : <Circle size={15} aria-hidden="true" />}
    {complete ? 'Completed' : attempted ? 'Practice recorded' : 'Not completed'}
  </span>
}

export function ChapterCompletion({ chapterId, record, loading, error, reload, update, mutating, beginMutation, finishMutation }) {
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState('')
  const [failed, setFailed] = useState(false)
  const complete = record?.completed === true
  const save = async () => {
    if (!beginMutation()) return
    setSaving(true)
    setMessage('')
    setFailed(false)
    try {
      const { data } = await saveChapterCompletion(chapterId, !complete)
      if (data?.chapterId !== chapterId || data.completed !== !complete) throw new Error('Unconfirmed change')
      update(data)
      setMessage(data.completed ? 'Chapter completion saved.' : 'Chapter reopened.')
    } catch {
      setFailed(true)
      setMessage('Your change could not be confirmed. Reload your progress before trying again.')
      reload()
    } finally { setSaving(false); finishMutation() }
  }
  return <section className="curriculum-panel curriculum-completion" aria-label="Chapter progress">
    <div>
      <h2>Chapter progress</h2>
      <p className="curriculum-muted">Mark this chapter complete when you have reviewed the material. Completion is your own study milestone.</p>
    </div>
    {loading ? <p role="status">Loading your progress…</p> : error ?
      <div role="alert"><p>Progress is unavailable.</p><button type="button" className="btn-outline" onClick={reload}>Reload progress</button></div> :
      <div className="curriculum-action-row"><ChapterStatus record={record} />
        <button type="button" className={complete ? 'btn-outline' : 'btn-primary'} disabled={saving || mutating} onClick={save}>
          {saving ? 'Saving…' : complete ? 'Reopen chapter' : 'Mark complete'}
        </button>
      </div>}
    {message && <p role={failed ? 'alert' : 'status'} className="curriculum-muted">{message}</p>}
  </section>
}

export function ChapterPracticeAssessment({ chapterId, questions, record, progress }) {
  const [ratings, setRatings] = useState({})
  const [confirmed, setConfirmed] = useState(false)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState('')
  const [failed, setFailed] = useState(false)
  const [uncertain, setUncertain] = useState(false)
  const [baseline, setBaseline] = useState(0)
  const total = questions.length
  const answered = Object.keys(ratings).length
  const correct = Object.values(ratings).filter(value => value === 'correct').length
  if (!total) return null
  // If the network dropped after a save, retry is unsafe until server state is
  // reloaded and checked. There is no automatic re-submission.
  const reconciled = uncertain && !progress.loading && !progress.error && (record?.attempts ?? 0) > baseline
  const save = async event => {
    event.preventDefault()
    if (answered !== total || !confirmed || saving || progress.loading || progress.error || uncertain || !progress.beginMutation()) return
    setSaving(true); setFeedback(''); setFailed(false); setBaseline(record?.attempts ?? 0)
    try {
      const { data } = await saveChapterPractice(chapterId, correct, total)
      if (data?.chapterId !== chapterId || data.attempts !== (record?.attempts ?? 0) + 1) throw new Error('Unconfirmed practice')
      progress.update(data)
      setRatings({}); setConfirmed(false)
      setFeedback('Self-assessment recorded. Review questions you found difficult before starting another practice session.')
    } catch {
      setFailed(true); setUncertain(true)
      setFeedback('The submission could not be confirmed. Check your saved attempts before recording another assessment.')
      progress.reload()
    } finally { setSaving(false); progress.finishMutation() }
  }
  return <form className="curriculum-assessment" onSubmit={save}>
    <h3><ClipboardCheck aria-hidden="true" size={20} /> Record a practice self-assessment</h3>
    <p className="curriculum-muted">Answer the questions independently, compare your work with the chapter notes or a reliable reference, and record your own assessment. These results are self-assessed, not automatically graded or independently verified.</p>
    {progress.loading ? <p role="status">Loading practice history…</p> : progress.error ? <div role="alert"><p>Practice history is unavailable. Your assessment cannot be saved yet.</p><button type="button" className="btn-outline" onClick={progress.reload}>Reload progress</button></div> :
      <>
        {record?.attempts > 0 && <div className="curriculum-assessment-history">
          <strong>{record.attempts} recorded {record.attempts === 1 ? 'attempt' : 'attempts'}</strong>
          <span>{record.correctAnswers} of {record.totalQuestions} questions self-rated correct across all attempts</span>
        </div>}
        <div className="curriculum-assessment-questions">
          {questions.map((question, index) => <fieldset key={index} disabled={saving || uncertain} className="curriculum-rating">
            <legend>{index + 1}. {question}</legend>
            <label><input type="radio" name={`question-${index}`} value="correct" checked={ratings[index] === 'correct'} onChange={() => setRatings(previous => ({ ...previous, [index]: 'correct' }))} /> Correct after review</label>
            <label><input type="radio" name={`question-${index}`} value="review" checked={ratings[index] === 'review'} onChange={() => setRatings(previous => ({ ...previous, [index]: 'review' }))} /> Needs review</label>
          </fieldset>)}
        </div>
        <label className="curriculum-confirm"><input type="checkbox" checked={confirmed} disabled={saving || uncertain} onChange={event => setConfirmed(event.target.checked)} /> I have attempted and reviewed these questions myself.</label>
        <div className="curriculum-action-row">
          <span aria-live="polite">{answered} of {total} reviewed{answered === total ? ` · ${correct} self-rated correct` : ''}</span>
          <button type="submit" className="btn-primary" disabled={answered !== total || !confirmed || saving || uncertain || progress.mutating}>{saving ? 'Saving…' : 'Save self-assessment'}</button>
        </div>
        {uncertain && <div>
          <p role="status">{reconciled ? 'A new attempt is now in your saved history. Start a new assessment when ready.' : 'No additional attempt appeared in your saved history. Review the count before starting again.'}</p>
          <button type="button" className="btn-outline" onClick={() => { setRatings({}); setConfirmed(false); setUncertain(false); setFeedback(''); setFailed(false) }}>Start new assessment</button>
        </div>}
      </>}
    {feedback && <p role={failed ? 'alert' : 'status'}>{feedback}</p>}
  </form>
}
