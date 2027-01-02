import { useEffect, useState } from 'react'
import { useParams, useNavigate, Link, useLocation } from 'react-router-dom'
import { getExamAttemptResult } from '../services/apiService'
import {
  Award, Clock, CheckCircle2, XCircle, RotateCcw,
  BarChart2, ChevronRight, Trophy, AlertTriangle
} from 'lucide-react'

export default function ExamResultPage() {
  const { attemptId } = useParams()
  const navigate = useNavigate()
  const location = useLocation()
  const initialResult = location.state?.result || null
  const [result, setResult] = useState(initialResult)
  const [loading, setLoading] = useState(!initialResult)
  const [loadError, setLoadError] = useState(false)

  useEffect(() => {
    if (initialResult) return
    let active = true
    getExamAttemptResult(attemptId)
      .then(r => { if (active) setResult(r.data) })
      .catch(() => { if (active) setLoadError(true) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [attemptId, initialResult])

  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Loading results…</p>
    </div>
  )

  if (!result) return (
    <div className="page-container">
      <div className="empty-state">
        <AlertTriangle size={48} color="var(--warning)" />
        <h3>{loadError ? 'Could not load result' : 'Result not found'}</h3>
        {loadError && <p>Please check your connection and try again.</p>}
        <Link to="/exams" className="btn-primary">Back to Exams</Link>
      </div>
    </div>
  )

  if (result.status && result.status !== 'completed') return (
    <div className="page-container">
      <div className="empty-state">
        <AlertTriangle size={48} color="var(--warning)" />
        <h3>{result.status === 'expired' ? 'Exam time expired' : result.status === 'terminated' ? 'Attempt terminated' : 'Exam is still in progress'}</h3>
        <p>{result.terminationReason || (result.status === 'in_progress' ? 'Submit your exam to view a result.' : 'No late or terminated answers were graded.')}</p>
        <Link to="/exams" className="btn-primary">Back to Exams</Link>
      </div>
    </div>
  )
  const pct = result.percentage || 0
  const passed = pct >= 40
  const grade = pct >= 90 ? 'A+' : pct >= 80 ? 'A' : pct >= 70 ? 'B+' : pct >= 60 ? 'B' : pct >= 50 ? 'C' : pct >= 40 ? 'D' : 'F'
  const gradeColor = pct >= 60 ? 'var(--success)' : pct >= 40 ? 'var(--warning)' : 'var(--danger)'

  return (
    <div className="page-container" style={{ maxWidth: '760px', margin: '0 auto' }}>
      {/* Result Hero */}
      <div className={`result-hero ${passed ? 'result-pass' : 'result-fail'}`}>
        <div className="result-icon">
          {passed ? <Trophy size={48} color="var(--warning)" /> : <XCircle size={48} color="var(--danger)" />}
        </div>
        <h1 className="result-title">{passed ? 'Well Done!' : 'Keep Practicing!'}</h1>
        <div className="result-grade" style={{ color: gradeColor }}>{grade}</div>
        <div className="result-score">
          <span className="score-big">{result.score}</span>
          <span className="score-sep">/</span>
          <span className="score-total">{result.totalMarks}</span>
        </div>
        <div className="result-pct" style={{ color: gradeColor }}>{pct.toFixed(1)}%</div>
      </div>

      {/* Stats row */}
      <div className="result-stats">
        <div className="result-stat">
          <CheckCircle2 size={20} color="var(--success)" />
          <span className="stat-val">{result.correctAnswers ?? '–'}</span>
          <span className="stat-label">Correct</span>
        </div>
        <div className="result-stat">
          <XCircle size={20} color="var(--danger)" />
          <span className="stat-val">{result.wrongAnswers ?? '–'}</span>
          <span className="stat-label">Wrong</span>
        </div>
        <div className="result-stat">
          <Clock size={20} color="var(--text-muted)" />
          <span className="stat-val">{result.timeTakenMinutes ?? '–'}</span>
          <span className="stat-label">Min Taken</span>
        </div>
      </div>

      {/* Answer Review */}
      {result.reviewItems && result.reviewItems.length > 0 && (
        <div className="review-section">
          <h2 className="section-heading">
            <BarChart2 size={18} />
            Answer Review
          </h2>
          {result.reviewItems.map((item, i) => {
            const correct = item.isCorrect ?? (item.studentAnswer === item.correctAnswer)
            return (
              <div key={i} className={`review-item ${correct ? 'review-correct' : 'review-wrong'}`}>
                <div className="review-q-num">Q{i + 1}</div>
                <div className="review-q-body">
                  <p className="review-q-text">{item.questionText}</p>
                  <div className="review-answers">
                    <span className={`review-answer ${correct ? 'answer-correct' : 'answer-wrong'}`}>
                      {correct ? <CheckCircle2 size={13} /> : <XCircle size={13} />}
                      Your answer: <strong>{item.studentAnswer || 'Not answered'}</strong>
                    </span>
                    {!correct && (
                      <span className="review-answer answer-correct">
                        <CheckCircle2 size={13} />
                        Correct: <strong>{item.correctAnswer}</strong>
                      </span>
                    )}
                  </div>
                </div>
              </div>
            )
          })}
        </div>
      )}

      {/* Actions */}
      <div className="result-actions">
        <button className="btn-secondary-lg" onClick={() => navigate('/exams')}>
          <RotateCcw size={16} /> Back to Exams
        </button>
        <button className="btn-primary-lg" onClick={() => navigate('/dashboard')}>
          Dashboard <ChevronRight size={16} />
        </button>
      </div>
    </div>
  )
}
