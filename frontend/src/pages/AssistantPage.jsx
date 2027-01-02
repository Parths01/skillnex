import AiPrivacyNotice from '../components/ui/AiPrivacyNotice'
import AnswerFeedback from '../components/ui/AnswerFeedback'
import CurriculumSources from '../components/ui/CurriculumSources'
import CurriculumContext from '../components/ui/CurriculumContext'
import EducationContext from '../components/ui/EducationContext'
import { useEducationProfile } from '../components/ui/useEducationProfile'
import { useCurriculumContext } from '../components/ui/useCurriculumContext'
import { useSearchParams } from 'react-router-dom'
import { useState, useRef, useEffect } from 'react'
import { sendChat } from '../services/apiService'
import { useAuth } from '../context/auth-context'
import toast from 'react-hot-toast'
import { Send, Bot, User, Loader, BookOpen, BookmarkCheck } from 'lucide-react'

export default function AssistantPage() {
  const [params] = useSearchParams()
  const curriculumId = params.get('curriculumId') || ''
  return <AssistantWorkspace key={curriculumId} curriculumId={curriculumId} />
}

function AssistantWorkspace({ curriculumId }) {
  const { userRole } = useAuth()
  const context = useCurriculumContext(curriculumId)
  const education = useEducationProfile(userRole === 'student' && !curriculumId)
  const [messages, setMessages] = useState([
    { role: 'assistant', content: `Hi! I'm **Skillnex AI**, your ${userRole === 'teacher' ? 'teaching' : 'learning'} assistant. I can help with **academic explanations, notes and practice questions**. Ask a question about a subject or learning material. I cannot assist with unrelated requests or answers during active exams.` }
  ])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const bottomRef = useRef(null)

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const send = async () => {
    if (!input.trim() || loading || context.pending || context.error) return
    const userMsg = { role: 'user', content: input }
    setMessages(m => [...m, userMsg])
    setInput('')
    setLoading(true)

    try {
      const history = messages
        .filter(m => m.role !== 'assistant' || messages.indexOf(m) > 0)
        .map(m => ({ role: m.role, content: m.content }))

      const { data } = await sendChat({
        message: input,
        history,
        ...(context.chapter ? { curriculumId: context.chapter.id, ...(Number.isInteger(context.chapter.grade) ? { grade: context.chapter.grade } : {}) } : {}),
      })

      setMessages(m => [...m, {
        role: 'assistant',
        content: data.reply || data.message || 'I could not generate a response.',
        sourceMode: data.sourceMode,
        sources: data.sources,
        feedbackReceipt: data.feedbackReceipt,
      }])
    } catch (error) {
      const policyRejected = [400, 403].includes(error.response?.status)
      if (!policyRejected) toast.error('Failed to get AI response')
      setMessages(m => [...m, {
        role: 'assistant',
        content: policyRejected
          ? 'Skillnex AI is for academic explanations, notes and practice only. Please rephrase the request as a study question without personal information, unrelated requests or active exam answer assistance.'
          : 'Sorry, I am unavailable right now. Please try again.',
      }])
    } finally {
      setLoading(false)
    }
  }

  const handleKey = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      send()
    }
  }

  const renderContent = (text) => String(text ?? '').split(/(\*\*[^*]+\*\*)/g).map((part, index) =>
    part.startsWith('**') && part.endsWith('**')
      ? <strong key={index}>{part.slice(2, -2)}</strong>
      : part
  )

  return (
    <div className="assistant-page">
      <div className="assistant-header">
        <div className="assistant-title">
          <Bot size={24} />
          <h2>AI Study Assistant</h2>
        </div>
      </div>

      <AiPrivacyNotice />
      <CurriculumContext curriculumId={curriculumId} {...context} clearPath="/assistant" />
      {userRole === "student" && <EducationContext {...education} chapterSelected={Boolean(curriculumId)} />}
      <div className="chat-window">
        {messages.map((msg, i) => (
          <div key={i} className={`chat-message ${msg.role}`}>
            <div className="msg-avatar">
              {msg.role === 'assistant' ? <Bot size={16} /> : <User size={16} />}
            </div>
              <div className="msg-content">
                <div className="msg-bubble">{renderContent(msg.content)}</div>
                {msg.role === 'assistant' && msg.sourceMode && (
                  <div className="assistant-source-badge" title={msg.sourceMode === 'cached study answer' ? 'Reused a matching saved study explanation.' : undefined}>
                    {msg.sourceMode === 'cached study answer' ? <BookmarkCheck size={13} /> : <BookOpen size={11} />}
                    {msg.sourceMode === 'cached study answer' ? 'Saved study answer' : msg.sourceMode === 'curriculum excerpt' ? 'Curated study material' : msg.sourceMode.includes('curriculum') || msg.sourceMode.includes('context') ? 'Curriculum context + study AI' : 'Study AI'}
                  </div>
                )}
                {msg.role === 'assistant' && <CurriculumSources sources={msg.sources} />}
                {userRole === 'student' && msg.role === 'assistant' && <AnswerFeedback receipt={msg.feedbackReceipt} />}
              </div>
          </div>
        ))}
        {loading && (
          <div className="chat-message assistant">
            <div className="msg-avatar"><Bot size={16} /></div>
            <div className="msg-bubble loading-dots">
              <Loader size={16} className="spin" />
              <span>Thinking…</span>
            </div>
          </div>
        )}
        <div ref={bottomRef} />
      </div>

      <div className="chat-input-row">
        <textarea
          className="chat-textarea"
          placeholder="Ask an academic study question…"
          value={input}
          onChange={e => setInput(e.target.value)}
          onKeyDown={handleKey}
          rows={1}
          disabled={context.pending || context.error}
        />
        <button className="send-btn" aria-label="Send message" onClick={send} disabled={loading || context.pending || context.error || !input.trim()}>
          <Send size={18} />
        </button>
      </div>
    </div>
  )
}
