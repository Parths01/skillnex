import { useCallback, useEffect, useRef, useState } from 'react'
import { Camera, CameraOff, AlertTriangle, Eye } from 'lucide-react'

const WARNING_LIMIT = 3

export default function ProctoringMonitor({ onViolation }) {
  const videoRef = useRef(null)
  const [cameraActive, setCameraActive] = useState(false)
  const [warnings, setWarnings] = useState(0)
  const [violations, setViolations] = useState([])
  const streamRef = useRef(null)
  const warningCountRef = useRef(0)

  const addViolation = useCallback(message => {
    const entry = { time: new Date().toLocaleTimeString(), message }
    setViolations(previous => [...previous, entry])
    const next = warningCountRef.current + 1
    warningCountRef.current = next
    setWarnings(next)
    onViolation?.(entry, next)
  }, [onViolation])

  // Start webcam
  useEffect(() => {
    let mounted = true
    const cameraRequest = navigator.mediaDevices?.getUserMedia({ video: true, audio: false })
    if (!cameraRequest) return undefined

    cameraRequest
      .then(stream => {
        if (!mounted) {
          stream.getTracks().forEach(track => track.stop())
          return
        }
        streamRef.current = stream
        if (videoRef.current) {
          videoRef.current.srcObject = stream
          setCameraActive(true)
        }
      })
      .catch(() => {
        if (mounted) setCameraActive(false)
      })

    return () => {
      mounted = false
      streamRef.current?.getTracks().forEach(t => t.stop())
    }
  }, [])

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
          AI Proctoring
        </span>
      </div>

      {/* Webcam feed */}
      <div style={{ borderRadius: '8px', overflow: 'hidden', marginBottom: '8px', background: '#0f0a28', aspectRatio: '4/3' }}>
        {cameraActive ? (
          <video
            ref={videoRef}
            autoPlay
            muted
            playsInline
            style={{ width: '100%', height: '100%', objectFit: 'cover', transform: 'scaleX(-1)' }}
          />
        ) : (
          <div style={{ height: '100%', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: '4px' }}>
            <CameraOff size={24} color="#6b7280" />
            <span style={{ color: '#6b7280', fontSize: '10px' }}>Camera off</span>
          </div>
        )}
      </div>

      {/* Status */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '6px', marginBottom: '6px' }}>
        {cameraActive ? <Camera size={13} color="#22c55e" /> : <CameraOff size={13} color="#6b7280" />}
        <span style={{ color: cameraActive ? '#22c55e' : '#6b7280', fontSize: '11px' }}>
          {cameraActive ? 'Camera Active' : 'No Camera'}
        </span>
      </div>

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
