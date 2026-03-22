import { useState, useRef, useEffect } from 'react'
import { sendChat } from '../services/apiService'
import toast from 'react-hot-toast'
import { Send, Bot, User, Loader } from 'lucide-react'

export default function AssistantPage() {
  const [messages, setMessages] = useState([
    { role: 'assistant', content: "Hi! I'm **Skillnex AI**, your personal study assistant. Ask me anything about your subjects, and I'll explain clearly with examples! 🎓" }
  ])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [subject, setSubject] = useState('')
  const bottomRef = useRef(null)

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const send = async () => {
    if (!input.trim()) return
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
        subjectContext: subject || null,
      })

      setMessages(m => [...m, { role: 'assistant', content: data.reply || data.message || 'I could not generate a response.' }])
    } catch (err) {
      toast.error('Failed to get AI response')
      setMessages(m => [...m, { role: 'assistant', content: 'Sorry, I am unavailable right now. Please try again.' }])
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

  const renderContent = (text) => {
    return text.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
  }

  return (
    <div className="assistant-page">
      <div className="assistant-header">
        <div className="assistant-title">
          <Bot size={24} />
          <h2>AI Study Assistant</h2>
        </div>
        <div className="subject-context">
          <input
            type="text"
            placeholder="Subject context (optional)…"
            value={subject}
            onChange={e => setSubject(e.target.value)}
            className="subject-input"
          />
        </div>
      </div>

      <div className="chat-window">
        {messages.map((msg, i) => (
          <div key={i} className={`chat-message ${msg.role}`}>
            <div className="msg-avatar">
              {msg.role === 'assistant' ? <Bot size={16} /> : <User size={16} />}
            </div>
            <div
              className="msg-bubble"
              dangerouslySetInnerHTML={{ __html: renderContent(msg.content) }}
            />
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
          placeholder="Ask anything about your studies…"
          value={input}
          onChange={e => setInput(e.target.value)}
          onKeyDown={handleKey}
          rows={1}
        />
        <button className="send-btn" onClick={send} disabled={loading || !input.trim()}>
          <Send size={18} />
        </button>
      </div>
    </div>
  )
}
