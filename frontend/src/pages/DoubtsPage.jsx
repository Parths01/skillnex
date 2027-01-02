import AiPrivacyNotice from '../components/ui/AiPrivacyNotice'
import AnswerFeedback from '../components/ui/AnswerFeedback'
import CurriculumSources from '../components/ui/CurriculumSources'
import CurriculumContext from '../components/ui/CurriculumContext'
import EducationContext from '../components/ui/EducationContext'
import { useEducationProfile } from '../components/ui/useEducationProfile'
import { useCurriculumContext } from '../components/ui/useCurriculumContext'
import { useSearchParams } from 'react-router-dom'
import { useCallback, useState, useEffect } from 'react'
import { submitDoubt, getMyDoubts } from '../services/apiService'
import { useAuth } from '../context/auth-context'
import toast from 'react-hot-toast'
import { HelpCircle, Send, CheckCircle2, Clock, MessageSquareQuote, History } from 'lucide-react'

export default function DoubtsPage() {
  const [params] = useSearchParams()
  const curriculumId = params.get('curriculumId') || ''
  return <DoubtWorkspace key={curriculumId} curriculumId={curriculumId} />
}

function DoubtWorkspace({ curriculumId }) {
  const { user } = useAuth()
  const context = useCurriculumContext(curriculumId)
  const education = useEducationProfile(user?.role === 'student' && !curriculumId)
  const [question, setQuestion] = useState('')
  const [subjectName, setSubjectName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [submitted, setSubmitted] = useState(null)
  const [pastDoubts, setPastDoubts] = useState([])
  const [loadingHistory, setLoadingHistory] = useState(false)

  const fetchHistory = useCallback(() => {
    if (!user?.id) return
    setLoadingHistory(true)
    getMyDoubts(user.id)
      .then(res => setPastDoubts(res.data || []))
      .catch(() => {})
      .finally(() => setLoadingHistory(false))
  }, [user?.id])

  useEffect(() => {
    fetchHistory()
  }, [fetchHistory])

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!question.trim() || context.pending || context.error) return
    setSubmitting(true)
    try {
      const { data } = await submitDoubt({
        studentId: user?.id,
        question,
        subjectName: subjectName.trim() || null,
        subjectId: null,
        imageUrl: null,
        ...(context.chapter ? { curriculumId: context.chapter.id, ...(Number.isInteger(context.chapter.grade) ? { grade: context.chapter.grade } : {}) } : {}),
      })
      setSubmitted(data)
      setPastDoubts(prev => [data, ...prev])
      setQuestion('')
      toast.success(data.aiAnswer ? 'Doubt submitted. Study response ready.' : 'Doubt submitted for follow-up.')
    } catch (error) {
      toast.error([400, 403].includes(error.response?.status) ? 'Please submit an academic study question without personal details or active exam answers.' : 'Failed to submit doubt')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="doubts-page page-container" style={{ maxWidth: '800px', margin: '0 auto' }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">
            <HelpCircle size={26} />
            Academic Doubt Solver
          </h1>
          <p className="page-subtitle">Submit an academic question for a study-focused explanation or teacher follow-up.</p>
        </div>
      </div>

      <div className="doubt-form-card">
        <AiPrivacyNotice />
        <CurriculumContext curriculumId={curriculumId} {...context} clearPath="/doubts" />
        {user?.role === "student" && <EducationContext {...education} chapterSelected={Boolean(curriculumId)} />}
        <form onSubmit={handleSubmit}>
          <div className="form-group" style={{ marginBottom: '1rem' }}>
            <label>Subject (optional)</label>
            <input
              type="text"
              placeholder="e.g. Mathematics, Physics, Chemistry…"
              value={subjectName}
              onChange={e => setSubjectName(e.target.value)}
              className="form-input"
            />
          </div>
          <div className="form-group" style={{ marginBottom: '1.2rem' }}>
            <label>Your Question *</label>
            <textarea
              rows={4}
              placeholder="Describe your doubt clearly. E.g. 'How do I solve 2x² - 4x + 2 = 0?' or 'Explain Snell\'s law of refraction.'"
              value={question}
              onChange={e => setQuestion(e.target.value)}
              className="form-input"
              style={{ resize: 'vertical' }}
              required
            />
          </div>
          <button type="submit" className="btn-primary" disabled={submitting || context.pending || context.error || !question.trim()}>
            {submitting ? 'Getting AI Answer…' : <><Send size={16} /> Solve Doubt with AI</>}
          </button>
        </form>
      </div>

      {submitted && (
        <div className="doubt-result-card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: 'var(--primary)', fontWeight: 700, marginBottom: '8px' }}>
            <Clock size={16} />
            <span>Just Asked</span>
            {submitted.subjectName && (
              <span style={{ background: 'var(--primary-subtle)', color: 'var(--primary)', padding: '2px 8px', borderRadius: 'var(--radius-sm)', fontSize: '11px' }}>
                {submitted.subjectName}
              </span>
            )}
          </div>
          <p style={{ fontSize: '15px', color: 'var(--text-main)', fontWeight: 600, marginBottom: '1rem' }}>{submitted.question}</p>
          {submitted.aiAnswer && (
            <div className="doubt-answer-box">
              <div style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--success)', fontWeight: 700, fontSize: '13px', marginBottom: '8px' }}>
                <CheckCircle2 size={16} />
                <span>Study explanation</span>
              </div>
              <p style={{ color: 'var(--text-main)', whiteSpace: 'pre-line', lineHeight: 1.6, fontSize: '14px' }}>{submitted.aiAnswer}</p>
              <CurriculumSources sources={submitted.sources} />
              {user?.role === 'student' && <AnswerFeedback receipt={submitted.feedbackReceipt} />}
            </div>
          )}
        </div>
      )}

      {/* Past Doubts */}
      <div className="past-doubts-section">
        <div className="section-header">
          <h2 className="section-heading"><History size={18} /> Previous Inquiries ({pastDoubts.length})</h2>
        </div>
        {loadingHistory ? (
          <p style={{ color: 'var(--text-muted)', fontSize: '13px' }}>Loading past doubts…</p>
        ) : pastDoubts.length === 0 && !submitted ? (
          <div className="empty-state">
            <MessageSquareQuote size={40} />
            <p>No doubts asked yet. Submit your first question above!</p>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
            {pastDoubts.map(d => (
              <div key={d.id} className="card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                  <span style={{ fontSize: '12px', color: 'var(--primary)', fontWeight: 600 }}>{d.subjectName || 'General'}</span>
                  <span style={{ fontSize: '11px', color: 'var(--text-subtle)' }}>{d.createdAt ? new Date(d.createdAt).toLocaleDateString() : ''}</span>
                </div>
                <h4 style={{ color: 'var(--text-main)', fontSize: '14px', marginBottom: '8px' }}>{d.question}</h4>
                {d.aiAnswer && (
                  <div className="doubt-answer-box">
                    <p style={{ color: 'var(--text-main)', fontSize: '13px', whiteSpace: 'pre-line', lineHeight: 1.5 }}>{d.aiAnswer}</p>
                    <CurriculumSources sources={d.sources} />
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
