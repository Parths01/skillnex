import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import {
  getExams, getExamsBySubject, getMyExamAttempts
} from '../services/apiService'
import {
  ClipboardList, Clock, Award, Play, ChevronRight,
  Shield, AlertCircle, CheckCircle2, Lock
} from 'lucide-react'

const statusBadge = {
  completed: { bg: 'var(--success-bg)', text: 'var(--success-text)', icon: CheckCircle2, label: 'Completed' },
  in_progress: { bg: 'var(--warning-bg)', text: 'var(--warning-text)', icon: Clock, label: 'In Progress' },
  active: { bg: 'var(--primary-subtle)', text: 'var(--primary)', icon: Play, label: 'Available' },
  upcoming: { bg: 'var(--bg-section)', text: 'var(--text-muted)', icon: Lock, label: 'Upcoming' },
}

export default function ExamsPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [exams, setExams] = useState([])
  const [attempts, setAttempts] = useState({})
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      getExams(),
      user?.id ? getMyExamAttempts(user.id) : Promise.resolve({ data: [] })
    ])
      .then(([examsRes, attemptsRes]) => {
        setExams(examsRes.data || [])
        const map = {}
        ;(attemptsRes.data || []).forEach(a => {
          if (!map[a.examId] || a.id > map[a.examId].id) {
            map[a.examId] = a
          }
        })
        setAttempts(map)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  const getExamStatus = (exam) => {
    const attempt = attempts[exam.id]
    if (attempt?.status === 'completed') return 'completed'
    if (attempt?.status === 'in_progress') return 'in_progress'
    return exam.status || 'active'
  }

  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Loading exams…</p>
    </div>
  )

  const grouped = {
    active: exams.filter(e => ['active', 'in_progress'].includes(getExamStatus(e))),
    completed: exams.filter(e => getExamStatus(e) === 'completed'),
  }

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">
            <ClipboardList size={26} />
            Examinations
          </h1>
          <p className="page-subtitle">AI-proctored assessments to test your knowledge</p>
        </div>
        <div className="stats-chip">
          <Award size={16} />
          <span>{grouped.completed.length} / {exams.length} Completed</span>
        </div>
      </div>

      {exams.length === 0 ? (
        <div className="empty-state">
          <ClipboardList size={48} />
          <h3>No exams available</h3>
          <p>Check back later for upcoming assessments</p>
        </div>
      ) : (
        <>
          {grouped.active.length > 0 && (
            <section style={{ marginBottom: '2rem' }}>
              <h2 className="section-heading">Available Exams</h2>
              <div className="exam-grid">
                {grouped.active.map(exam => {
                  const status = getExamStatus(exam)
                  const s = statusBadge[status] || statusBadge.active
                  return (
                    <div key={exam.id} className="exam-card">
                      <div className="exam-card-header">
                        <div className="exam-icon-wrap">
                          <ClipboardList size={20} />
                        </div>
                        {exam.isProctored && (
                          <div className="proctor-badge">
                            <Shield size={11} />
                            <span>AI Proctored</span>
                          </div>
                        )}
                      </div>
                      <h3 className="exam-card-title">{exam.title}</h3>
                      <p className="exam-card-desc">{exam.description}</p>
                      <div className="exam-meta">
                        <span><Clock size={13} /> {exam.durationMinutes} min</span>
                        <span><Award size={13} /> {exam.totalMarks} marks</span>
                      </div>
                      <div className="exam-card-footer">
                        <span className="status-badge" style={{ backgroundColor: s.bg, color: s.text }}>
                          <s.icon size={11} />
                          {s.label}
                        </span>
                        <button
                          className="btn-take-exam"
                          onClick={() => navigate(`/exams/${exam.id}/take`)}
                        >
                          {status === 'in_progress' ? 'Resume' : 'Start Exam'}
                          <ChevronRight size={14} />
                        </button>
                      </div>
                    </div>
                  )
                })}
              </div>
            </section>
          )}

          {grouped.completed.length > 0 && (
            <section>
              <h2 className="section-heading">Completed Exams</h2>
              <div className="exam-grid">
                {grouped.completed.map(exam => {
                  const attempt = attempts[exam.id]
                  const isPassed = attempt?.percentage >= 50
                  return (
                    <div key={exam.id} className="exam-card exam-card--completed">
                      <div className="exam-card-header">
                        <div className="exam-icon-wrap" style={{ backgroundColor: 'var(--success-bg)', color: 'var(--success)' }}>
                          <CheckCircle2 size={20} />
                        </div>
                      </div>
                      <h3 className="exam-card-title">{exam.title}</h3>
                      {attempt && (
                        <div className="score-display">
                          <span className="score-big" style={{ color: isPassed ? 'var(--success)' : 'var(--danger)' }}>
                            {attempt.score}/{attempt.totalMarks}
                          </span>
                          <span className="score-pct">({attempt.percentage?.toFixed(1)}%)</span>
                        </div>
                      )}
                      <div className="exam-card-footer">
                        <span className="status-badge" style={{ backgroundColor: 'var(--success-bg)', color: 'var(--success-text)' }}>
                          <CheckCircle2 size={11} /> Completed
                        </span>
                        {attempt && (
                          <button
                            className="btn-take-exam btn-secondary"
                            onClick={() => navigate(`/exams/result/${attempt.id}`)}
                          >
                            View Results <ChevronRight size={14} />
                          </button>
                        )}
                      </div>
                    </div>
                  )
                })}
              </div>
            </section>
          )}
        </>
      )}
    </div>
  )
}
