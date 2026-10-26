import { useState, useRef, useEffect } from 'react'
import { sendChat } from '../services/apiService'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'
import { Send, Bot, User, Loader, Globe2, Database } from 'lucide-react'

export default function AssistantPage() {
  const { userRole } = useAuth()
  const [messages, setMessages] = useState([
    { role: 'assistant', content: `Hi! I'm **Skillnex AI**, your ${userRole === 'teacher' ? 'teaching' : userRole === 'admin' ? 'platform' : 'learning'} assistant. Ask me anything about your subjects, uploaded materials, or current topics from the web. I'll tailor the answer to your role. 🎓`, sourceMode: 'database + web' }
  ])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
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
      })

      setMessages(m => [...m, {
        role: 'assistant',
        content: data.reply || data.message || 'I could not generate a response.',
        sourceMode: data.sourceMode || 'web',
      }])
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
      </div>

      <div className="chat-window">
        {messages.map((msg, i) => (
          <div key={i} className={`chat-message ${msg.role}`}>
            <div className="msg-avatar">
              {msg.role === 'assistant' ? <Bot size={16} /> : <User size={16} />}
            </div>
              <div className="msg-content">
                <div
                  className="msg-bubble"
                  dangerouslySetInnerHTML={{ __html: renderContent(msg.content) }}
                />
                {msg.role === 'assistant' && msg.sourceMode && (
                  <div className="assistant-source-badge">
                    {msg.sourceMode.includes('database') ? <Database size={11} /> : <Globe2 size={11} />}
                    {msg.sourceMode === 'database + web' ? 'Skillnex data + web' : 'Web-assisted answer'}
                  </div>
                )}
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
