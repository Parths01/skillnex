import { useEffect, useRef, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import {
  getExamQuestions, startExamAttempt, submitExamAttempt
} from '../services/apiService'
import ProctoringMonitor from '../components/proctoring/ProctoringMonitor'
import {
  Clock, ChevronRight, ChevronLeft, AlertTriangle,
  Shield, Send, CheckCircle2
} from 'lucide-react'
import toast from 'react-hot-toast'

export default function ExamTakePage() {
  const { examId } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()

  const [exam, setExam] = useState(null)
  const [questions, setQuestions] = useState([])
  const [attemptId, setAttemptId] = useState(null)
  const [answers, setAnswers] = useState({})
  const [current, setCurrent] = useState(0)
  const [timeLeft, setTimeLeft] = useState(null)
  const [violations, setViolations] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [submitted, setSubmitted] = useState(false)
  const timerRef = useRef(null)

  useEffect(() => {
    const init = async () => {
      try {
        const questionsRes = await getExamQuestions(examId)
        setQuestions(questionsRes.data || [])

        const startRes = await startExamAttempt(examId, user?.id)
        setAttemptId(startRes.data.id)
        setExam(startRes.data)
        setTimeLeft((startRes.data.durationMinutes || 30) * 60)
      } catch (e) {
        toast.error('Failed to start exam')
        navigate('/exams')
      } finally {
        setLoading(false)
      }
    }
    init()
  }, [examId, user])

  // Countdown timer
  useEffect(() => {
    if (timeLeft === null || submitted) return
    if (timeLeft <= 0) {
      handleSubmit()
      return
    }
    timerRef.current = setTimeout(() => setTimeLeft(t => t - 1), 1000)
    return () => clearTimeout(timerRef.current)
  }, [timeLeft, submitted])

  const handleViolation = (entry, count) => {
    setViolations(prev => [...prev, entry])
    if (count >= 3) {
      toast.error('Too many violations! Exam will be auto-submitted.')
      setTimeout(handleSubmit, 2000)
    } else {
      toast.error(`⚠ Warning ${count}/3: ${entry.message}`)
    }
  }

  const handleSubmit = async () => {
    if (submitting || submitted) return
    setSubmitting(true)
    try {
      const res = await submitExamAttempt(attemptId, answers)
      setSubmitted(true)
      toast.success('Exam submitted!')
      navigate(`/exams/result/${attemptId}`, { state: { result: res.data } })
    } catch (e) {
      toast.error('Submission failed. Please try again.')
      setSubmitting(false)
    }
  }

  const formatTime = (s) => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`

  const answeredCount = Object.keys(answers).length
  const progress = questions.length ? (answeredCount / questions.length) * 100 : 0
  const isLowTime = timeLeft !== null && timeLeft < 120

  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Starting your exam…</p>
    </div>
  )

  const q = questions[current]

  return (
    <div className="exam-take-container">
      <ProctoringMonitor onViolation={handleViolation} examAttemptId={attemptId} />

      {/* Top bar */}
      <div className="exam-take-topbar">
        <div className="exam-topbar-title">
          <Shield size={18} color="#6366f1" />
          <span>AI-Proctored Exam</span>
        </div>
        <div className="exam-progress-wrap">
          <span style={{ fontSize: '13px', color: '#94a3b8' }}>
            {answeredCount}/{questions.length} answered
          </span>
          <div className="exam-progress-bar">
            <div className="exam-progress-fill" style={{ width: `${progress}%` }} />
          </div>
        </div>
        <div className={`exam-timer ${isLowTime ? 'timer-urgent' : ''}`}>
          <Clock size={16} />
          <span>{timeLeft !== null ? formatTime(timeLeft) : '--:--'}</span>
        </div>
      </div>

      {/* Main layout */}
      <div className="exam-take-body">
        {/* Question palette */}
        <div className="exam-palette">
          <p style={{ fontSize: '12px', color: '#94a3b8', marginBottom: '10px', fontWeight: 600 }}>
            Questions
          </p>
          <div className="palette-grid">
            {questions.map((_, i) => (
              <button
                key={i}
                className={`palette-btn ${i === current ? 'palette-current' : ''} ${answers[questions[i]?.id] ? 'palette-answered' : ''}`}
                onClick={() => setCurrent(i)}
              >
                {i + 1}
              </button>
            ))}
          </div>
          <button
            className="btn-submit-exam"
            onClick={handleSubmit}
            disabled={submitting}
          >
            {submitting ? 'Submitting…' : (
              <><Send size={15} /> Submit Exam</>
            )}
          </button>
        </div>

        {/* Question card */}
        {q && (
          <div className="exam-question-card">
            <div className="question-number-badge">Q{current + 1} of {questions.length}</div>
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
                  <Send size={16} /> Submit
                </button>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
