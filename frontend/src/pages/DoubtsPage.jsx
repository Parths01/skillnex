import { useState } from 'react'
import { submitDoubt, getMyDoubts } from '../services/apiService'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'
import { HelpCircle, Send, CheckCircle, Clock } from 'lucide-react'

export default function DoubtsPage() {
  const { user } = useAuth()
  const [question, setQuestion] = useState('')
  const [subjectName, setSubjectName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [submitted, setSubmitted] = useState(null)

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!question.trim()) return
    setSubmitting(true)
    try {
      const { data } = await submitDoubt({
        studentId: user?.id,
        question,
        subjectName,
        subjectId: null,
        imageUrl: null,
      })
      setSubmitted(data)
      setQuestion('')
      setSubjectName('')
      toast.success('Doubt submitted! AI is answering…')
    } catch {
      toast.error('Failed to submit doubt')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="doubts-page">
      <div className="page-header">
        <HelpCircle size={24} />
        <div>
          <h2>Ask a Doubt</h2>
          <p>Submit your question and get an instant AI-powered explanation.</p>
        </div>
      </div>

      <div className="doubt-form-card">
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Subject (optional)</label>
            <input
              type="text"
              placeholder="e.g. Mathematics, Physics…"
              value={subjectName}
              onChange={e => setSubjectName(e.target.value)}
            />
          </div>
          <div className="form-group">
            <label>Your Question *</label>
            <textarea
              rows={4}
              placeholder="Describe your doubt clearly. E.g. 'How does photosynthesis work?' or 'Solve: 2x + 5 = 15'"
              value={question}
              onChange={e => setQuestion(e.target.value)}
              required
            />
          </div>
          <button type="submit" className="btn-primary" disabled={submitting || !question.trim()}>
            {submitting ? 'Getting AI Answer…' : <><Send size={16} /> Ask AI</>}
          </button>
        </form>
      </div>

      {submitted && (
        <div className="doubt-result-card">
          <div className="doubt-question">
            <Clock size={16} />
            <strong>Your question:</strong>
            <p>{submitted.question}</p>
          </div>
          {submitted.aiAnswer && (
            <div className="doubt-answer">
              <div className="answer-header">
                <CheckCircle size={16} />
                <strong>AI Answer</strong>
              </div>
              <p className="answer-text">{submitted.aiAnswer}</p>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
