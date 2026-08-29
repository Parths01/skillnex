import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { getQuizQuestions, submitQuiz } from '../services/apiService'
import {
  Clock, ChevronLeft, ChevronRight, CheckCircle2,
  XCircle, Send, BookOpen, Trophy
} from 'lucide-react'
import toast from 'react-hot-toast'

export default function QuizTakePage() {
  const { quizId } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()

  const [questions, setQuestions] = useState([])
  const [answers, setAnswers] = useState({})
  const [current, setCurrent] = useState(0)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [result, setResult] = useState(null)

  useEffect(() => {
    getQuizQuestions(quizId)
      .then(r => setQuestions(r.data || []))
      .catch(() => toast.error('Failed to load quiz'))
      .finally(() => setLoading(false))
  }, [quizId])

  const handleSubmit = async () => {
    setSubmitting(true)
    try {
      const payload = { studentId: user?.id, answers }
      const res = await submitQuiz(quizId, payload)
      setResult(res.data)
      toast.success('Quiz submitted!')
    } catch (e) {
      toast.error('Submission failed')
      setSubmitting(false)
    }
  }

  if (loading) return (
    <div className="page-loading"><div className="spinner" /><p>Loading quiz…</p></div>
  )

  // Show result screen
  if (result) {
    const pct = result.percentage || 0
    const passed = pct >= 50
    return (
      <div className="page-container" style={{ maxWidth: '600px', margin: '2rem auto' }}>
        <div className={`result-hero ${passed ? 'result-pass' : 'result-fail'}`}>
          {passed ? <Trophy size={48} color="#fbbf24" /> : <XCircle size={48} color="#ef4444" />}
          <h1 className="result-title">{passed ? 'Great Job!' : 'Keep Going!'}</h1>
          <div className="result-score">
            <span className="score-big">{result.score}</span>
            <span className="score-sep">/</span>
            <span className="score-total">{result.totalMarks}</span>
          </div>
          <div className="result-pct" style={{ color: passed ? '#22c55e' : '#ef4444' }}>
            {pct.toFixed(1)}%
          </div>
        </div>
        <div className="result-actions">
          <button className="btn-secondary-lg" onClick={() => navigate(-1)}>
            <ChevronLeft size={16} /> Back
          </button>
          <button className="btn-primary-lg" onClick={() => navigate('/subjects')}>
            <BookOpen size={16} /> Continue Learning
          </button>
        </div>
      </div>
    )
  }

  const q = questions[current]
  const answeredCount = Object.keys(answers).length

  return (
    <div className="page-container" style={{ maxWidth: '720px', margin: '0 auto' }}>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <div>
          <h1 className="page-title" style={{ fontSize: '1.4rem', marginBottom: '0' }}>
            <BookOpen size={22} style={{ color: '#6366f1' }} />
            Quiz
          </h1>
          <p style={{ color: '#94a3b8', fontSize: '13px' }}>
            Question {current + 1} of {questions.length} · {answeredCount} answered
          </p>
        </div>
        <div className="exam-progress-wrap" style={{ width: '200px' }}>
          <div className="exam-progress-bar">
            <div className="exam-progress-fill" style={{ width: `${(answeredCount / questions.length) * 100}%` }} />
          </div>
        </div>
      </div>

      {/* Question */}
      {q && (
        <div className="exam-question-card">
          <div className="question-number-badge">Q{current + 1}</div>
          <h2 className="question-text">{q.questionText}</h2>
          <div className="options-list">
            {['A', 'B', 'C', 'D'].map(opt => {
              const text = q[`option${opt}`]
              if (!text) return null
              const selected = answers[q.id] === opt
              return (
                <button
                  key={opt}
                  className={`option-btn ${selected ? 'option-selected' : ''}`}
                  onClick={() => setAnswers(prev => ({ ...prev, [q.id]: opt }))}
                >
                  <span className="option-label">{opt}</span>
                  <span className="option-text">{text}</span>
                  {selected && <CheckCircle2 size={16} className="option-check" />}
                </button>
              )
            })}
          </div>

          <div className="question-nav">
            <button
              className="btn-nav"
              onClick={() => setCurrent(c => Math.max(0, c - 1))}
              disabled={current === 0}
            >
              <ChevronLeft size={16} /> Previous
            </button>
            {current < questions.length - 1 ? (
              <button
                className="btn-nav btn-nav-next"
                onClick={() => setCurrent(c => c + 1)}
              >
                Next <ChevronRight size={16} />
              </button>
            ) : (
              <button
                className="btn-nav btn-nav-submit"
                onClick={handleSubmit}
                disabled={submitting}
              >
                <Send size={16} />
                {submitting ? 'Submitting…' : 'Submit Quiz'}
              </button>
            )}
          </div>
        </div>
      )}

      {/* Palette */}
      <div className="palette-grid" style={{ marginTop: '1.5rem' }}>
        {questions.map((qItem, i) => (
          <button
            key={i}
            className={`palette-btn ${i === current ? 'palette-current' : ''} ${answers[qItem.id] ? 'palette-answered' : ''}`}
            onClick={() => setCurrent(i)}
          >
            {i + 1}
          </button>
        ))}
      </div>
    </div>
  )
}
