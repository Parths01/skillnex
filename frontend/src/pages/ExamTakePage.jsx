import { useCallback, useEffect, useRef, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import api, {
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
  const navigate = useNavigate()

  const [questions, setQuestions] = useState([])
  const [attemptId, setAttemptId] = useState(null)
  const [proctored, setProctored] = useState(false)
  const [answers, setAnswers] = useState({})
  const [current, setCurrent] = useState(0)
  const [timeLeft, setTimeLeft] = useState(null)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [submitted, setSubmitted] = useState(false)
  const timerRef = useRef(null)
  const deadlineRef = useRef(null)
  const submitRef = useRef(null)
  const submissionStartedRef = useRef(false)

  const handleSubmit = useCallback(async () => {
    if (submissionStartedRef.current || submitted || !attemptId) return
    submissionStartedRef.current = true
    setSubmitting(true)
    try {
      const res = await submitExamAttempt(attemptId, answers)
      setSubmitted(true)
      if (['expired', 'terminated'].includes(res.data.status)) toast.error('Attempt closed without grading.')
      else toast.success('Exam submitted!')
      navigate(`/exams/result/${attemptId}`, { state: { result: res.data } })
    } catch {
      submissionStartedRef.current = false
      toast.error('Submission failed. Please try again.')
      setSubmitting(false)
    }
  }, [answers, attemptId, navigate, submitted])

  const handleViolation = useCallback(async (entry, count) => {
    if (!attemptId || submitted || submissionStartedRef.current) return
    try {
      await api.post('/api/proctor/log', { examAttemptId: attemptId, violationType: 'browser_event', violationMessage: entry.message, warningCount: count })
      if (count >= 3 && !submissionStartedRef.current) {
        submissionStartedRef.current = true
        setSubmitting(true)
        try {
          await api.post('/api/proctor/terminate', { attemptId, reason: 'Three browser-focus warnings' })
          setSubmitted(true)
          toast.error('Exam terminated after repeated browser warnings.')
          navigate(`/exams/result/${attemptId}`)
        } catch {
          submissionStartedRef.current = false
          setSubmitting(false)
          toast.error('Could not record termination. Contact your instructor.')
        }
      } else {
        toast.error(`Warning ${count}/3: ${entry.message}`)
      }
    } catch {
      toast.error('Could not record browser warning.')
    }
  }, [attemptId, submitted, navigate])

  useEffect(() => {
    const init = async () => {
      try {
        const startRes = await startExamAttempt(examId)
        const attempt = startRes.data
        if (['completed', 'terminated', 'expired'].includes(attempt.status)) {
          navigate(`/exams/result/${attempt.id}`, { replace: true })
          return
        }
        const seconds = attempt.remainingSeconds ?? (attempt.durationMinutes || 30) * 60
        deadlineRef.current = performance.now() + seconds * 1000
        const questionsRes = await getExamQuestions(examId, { size: 100, page: 0, sort: 'id,asc' })
        const allQuestions = [...(questionsRes.data || [])]
        for (let page = 1; page < (questionsRes.page?.totalPages || 1); page++) {
          const next = await getExamQuestions(examId, { size: 100, page, sort: 'id,asc' })
          allQuestions.push(...(next.data || []))
        }
        setQuestions(allQuestions)
        setProctored(attempt.proctored === true)
        setAttemptId(attempt.id)
        setTimeLeft(Math.max(0, Math.floor((deadlineRef.current - performance.now()) / 1000)))
      } catch (error) {
        toast.error(error.response?.status === 409 ? 'This exam is not open yet or is closed.' : 'Failed to start exam')
        navigate('/exams')
      } finally {
        setLoading(false)
      }
    }
    init()
  }, [examId, navigate])

  useEffect(() => {
    submitRef.current = handleSubmit
  }, [handleSubmit])

  // Countdown timer
  useEffect(() => {
    if (timeLeft === null || submitted) return
    if (timeLeft <= 0) {
      submitRef.current?.()
      return
    }
    timerRef.current = setTimeout(() => setTimeLeft(Math.max(0, Math.floor((deadlineRef.current - performance.now()) / 1000))), 1000)
    return () => clearTimeout(timerRef.current)
  }, [timeLeft, submitted])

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
      {proctored && <ProctoringMonitor onViolation={handleViolation} />}

      {/* Top bar */}
      <div className="exam-take-topbar">
        <div className="exam-topbar-title">
          <Shield size={18} color="#6366f1" />
          <span>{proctored ? 'Browser-monitored exam' : 'Timed exam'}</span>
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
