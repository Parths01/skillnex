import { useCallback, useEffect, useRef, useState } from 'react'
import { AlertTriangle, Eye } from 'lucide-react'

const WARNING_LIMIT = 3

export default function ProctoringMonitor({ onViolation }) {
  const [warnings, setWarnings] = useState(0)
  const [violations, setViolations] = useState([])
  const warningCountRef = useRef(0)
  const lastWarningRef = useRef(0)

  const addViolation = useCallback(message => {
    const now = Date.now()
    if (now - lastWarningRef.current < 1000) return
    lastWarningRef.current = now
    const entry = { time: new Date().toLocaleTimeString(), message }
    setViolations(previous => [...previous, entry])
    const next = warningCountRef.current + 1
    warningCountRef.current = next
    setWarnings(next)
    onViolation?.(entry, next)
  }, [onViolation])

  // Tab-switch / window blur detection
  useEffect(() => {
    const handleBlur = () => addViolation('Tab switch or window blur detected')
    const handleVisibility = () => {
      if (document.hidden) addViolation('Page hidden (tab switch detected)')
    }

    window.addEventListener('blur', handleBlur)
    document.addEventListener('visibilitychange', handleVisibility)
    return () => {
      window.removeEventListener('blur', handleBlur)
      document.removeEventListener('visibilitychange', handleVisibility)
    }
  }, [addViolation])

  // Right-click / copy-paste prevention
  useEffect(() => {
    const preventDefault = (e) => e.preventDefault()
    document.addEventListener('contextmenu', preventDefault)
    document.addEventListener('copy', preventDefault)
    document.addEventListener('paste', preventDefault)
    return () => {
      document.removeEventListener('contextmenu', preventDefault)
      document.removeEventListener('copy', preventDefault)
      document.removeEventListener('paste', preventDefault)
    }
  }, [])

  const alertColor = warnings === 0 ? '#22c55e' : warnings < WARNING_LIMIT ? '#f59e0b' : '#ef4444'

  return (
    <div className="proctor-monitor" style={{
      position: 'fixed', top: '80px', right: '16px', zIndex: 1000,
      background: 'rgba(15, 10, 40, 0.95)',
      border: `1px solid ${alertColor}`,
      borderRadius: '12px', padding: '12px', width: '200px',
      boxShadow: `0 0 20px ${alertColor}33`
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '6px', marginBottom: '8px' }}>
        <Eye size={14} color={alertColor} />
        <span style={{ color: alertColor, fontSize: '11px', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.05em' }}>
          Browser monitoring
        </span>
      </div>

      <p style={{ color: '#cbd5e1', fontSize: '11px', marginBottom: '8px' }}>
        Detects browser focus changes only. No camera, microphone or AI surveillance.
      </p>

      {/* Warning counter */}
      {warnings > 0 && (
        <div style={{
          display: 'flex', alignItems: 'center', gap: '6px',
          background: `${alertColor}22`, borderRadius: '6px', padding: '6px 8px'
        }}>
          <AlertTriangle size={13} color={alertColor} />
          <span style={{ color: alertColor, fontSize: '11px', fontWeight: 600 }}>
            {warnings} Warning{warnings > 1 ? 's' : ''}
          </span>
        </div>
      )}

      {/* Recent violations */}
      {violations.length > 0 && (
        <div style={{ marginTop: '6px', maxHeight: '80px', overflowY: 'auto' }}>
          {violations.slice(-3).map((v, i) => (
            <div key={i} style={{ color: '#f59e0b', fontSize: '9px', marginBottom: '2px', lineHeight: 1.3 }}>
              [{v.time}] {v.message}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
