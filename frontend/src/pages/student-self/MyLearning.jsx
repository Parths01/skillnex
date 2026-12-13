import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getSubjects, getTopics, getProgressOverview } from '../../services/apiService'
import { useAuth } from '../../context/auth-context'
import { BookOpen, ChevronRight, CheckCircle2, Lock, Brain, Play, BarChart2 } from 'lucide-react'
import EmptyState from '../../components/ui/EmptyState'

const SUBJECT_COLORS = ['#4F46E5', '#7C3AED', '#0EA5E9', '#059669']

export default function MyLearning() {
  const { user } = useAuth()
  const [subjects, setSubjects]     = useState([])
  const [topics, setTopics]         = useState({})
  const [overview, setOverview]     = useState(null)
  const [selectedSub, setSelectedSub] = useState(null)
  const [loading, setLoading]       = useState(true)

  useEffect(() => {
    Promise.all([getSubjects(), user?.id ? getProgressOverview(user.id) : Promise.resolve({ data: null })])
      .then(([subR, ovR]) => {
        const subs = subR.data || []
        setSubjects(subs)
        setOverview(ovR.data)
        if (subs.length > 0) setSelectedSub(subs[0])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user])

  useEffect(() => {
    if (!selectedSub) return
    if (topics[selectedSub.id]) return
    getTopics(selectedSub.id)
      .then(r => setTopics(prev => ({ ...prev, [selectedSub.id]: r.data || [] })))
      .catch(() => {})
  }, [selectedSub, topics])

  const getProgress = (subjectId) => {
    const prog = overview?.subjectProgress?.find(p => p.subjectId === subjectId)
    return prog ? Math.round(prog.completionPercentage || 0) : 0
  }

  if (loading) return <div className="page-loading"><div className="spinner" /><p>Loading your learning plan…</p></div>

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><BookOpen size={24} /> My Learning</h1>
          <p className="page-subtitle">Browse your subjects, explore topics, and generate AI study notes.</p>
        </div>
      </div>

      {subjects.length === 0 ? (
        <EmptyState icon={BookOpen} title="No subjects available" message="Subjects will appear here once they are assigned." />
      ) : (
        <div className="learning-layout">
          {/* Subject sidebar */}
          <div className="learning-sidebar">
            <div className="learning-sidebar-title">Subjects</div>
            {subjects.map((s, i) => {
              const pct = getProgress(s.id)
              return (
                <button
                  key={s.id}
                  className={`learning-subject-btn ${selectedSub?.id === s.id ? 'active' : ''}`}
                  onClick={() => setSelectedSub(s)}
                  style={{ '--subject-color': SUBJECT_COLORS[i % SUBJECT_COLORS.length] }}
                >
                  <div className="subject-btn-name">{s.name}</div>
                  <div className="subject-btn-pct">{pct}%</div>
                </button>
              )
            })}
          </div>

          {/* Topic viewer */}
          <div className="learning-main">
            {selectedSub && (
              <>
                <div className="learning-subject-header">
                  <div>
                    <h2 className="learning-subject-name">{selectedSub.name}</h2>
                    <p className="learning-subject-desc">{selectedSub.description}</p>
                  </div>
                  <Link to={`/subjects/${selectedSub.id}`} className="btn-primary">
                    <Brain size={15} /> Open AI Workspace
                  </Link>
                </div>

                {/* Progress bar */}
                <div className="progress-item" style={{ marginBottom: '24px' }}>
                  <div className="progress-item-header">
                    <span className="progress-subject-name">Subject Progress</span>
                    <span className="progress-pct">{getProgress(selectedSub.id)}%</span>
                  </div>
                  <div className="progress-track">
                    <div className="progress-fill" style={{ width: `${getProgress(selectedSub.id)}%` }} />
                  </div>
                </div>

                {/* Topic list */}
                <div className="topic-grid">
                  {(topics[selectedSub.id] || []).map((t, i) => {
                    const completed = (overview?.subjectProgress?.find(p => p.subjectId === selectedSub.id)?.topicsCompleted || 0) > i
                    return (
                      <Link key={t.id} to={`/subjects/${selectedSub.id}`} className="topic-card">
                        <div className="topic-card-icon" style={{ color: completed ? 'var(--success)' : 'var(--text-muted)' }}>
                          {completed ? <CheckCircle2 size={20} /> : <Lock size={20} />}
                        </div>
                        <div className="topic-card-body">
                          <div className="topic-card-title">{t.title}</div>
                          <div className="topic-card-desc">{t.description?.substring(0, 70)}</div>
                        </div>
                        <div className="topic-card-actions">
                          <Link to={`/subjects/${selectedSub.id}`} className="btn-primary-sm">
                            <Brain size={12} /> Study
                          </Link>
                        </div>
                      </Link>
                    )
                  })}
                  {(topics[selectedSub.id] || []).length === 0 && (
                    <div className="section-empty"><BookOpen size={36} /><p>No topics added yet.</p></div>
                  )}
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
