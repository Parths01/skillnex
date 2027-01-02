import { useState } from 'react'
import { ThumbsUp, ThumbsDown } from 'lucide-react'
import api from '../../services/apiService'

export default function AnswerFeedback({ receipt }) {
  if (!receipt) return null
  return <FeedbackControls key={receipt} receipt={receipt} />
}

function FeedbackControls({ receipt }) {
  const [selected, setSelected] = useState(null)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const submit = async helpful => {
    if (pending || selected !== null) return
    setPending(true)
    setError('')
    try {
      const { data } = await api.post('/api/ai/feedback', { receipt, helpful })
      if (typeof data?.helpful !== 'boolean') throw new Error('Missing feedback confirmation')
      setSelected(data.helpful)
    } catch (err) {
      setError([400, 404, 409].includes(err.response?.status)
        ? 'Feedback is no longer available for this answer.'
        : 'Feedback could not be saved. You can try again.')
    } finally {
      setPending(false)
    }
  }
  return <div aria-label="Study answer feedback" style={{ marginTop: '0.65rem', color: 'var(--text-muted)' }}>
    <div style={{ fontSize: '0.8rem', marginBottom: '0.3rem' }}>Was this study explanation helpful?</div>
    <div role="group" aria-label="Rate study answer" style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
      <button type="button" className="btn-secondary" style={{ padding: '0.4rem 0.65rem' }}
        disabled={pending || selected !== null} aria-pressed={selected === true} onClick={() => submit(true)}>
        <ThumbsUp size={14} aria-hidden="true" /> Helpful
      </button>
      <button type="button" className="btn-secondary" style={{ padding: '0.4rem 0.65rem' }}
        disabled={pending || selected !== null} aria-pressed={selected === false} onClick={() => submit(false)}>
        <ThumbsDown size={14} aria-hidden="true" /> Not helpful
      </button>
    </div>
    {selected !== null && <p role="status" style={{ fontSize: '0.75rem', marginTop: '0.35rem' }}>Feedback saved. Learner ratings do not verify factual accuracy.</p>}
    {error && <p role="alert" style={{ fontSize: '0.75rem', marginTop: '0.35rem' }}>{error}</p>}
  </div>
}
