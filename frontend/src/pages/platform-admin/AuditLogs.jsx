import { useState } from 'react'
import { FileText, Shield, AlertTriangle, CheckCircle2, Activity, User } from 'lucide-react'

// Static demo audit log data
const AUDIT_LOGS = [
  { id: 1, action: 'User Login',          actor: 'admin@skillnex.com',        role: 'platform_admin', detail: 'Successful login from 192.168.1.1', level: 'info',    ts: '2026-08-29 23:12:01' },
  { id: 2, action: 'School Registered',   actor: 'admin@skillnex.com',        role: 'platform_admin', detail: 'Registered: Sunrise International School', level: 'success', ts: '2026-08-29 22:45:00' },
  { id: 3, action: 'Exam Created',        actor: 'amit.teacher@skillnex.com', role: 'teacher',        detail: 'Created: Mathematics Mid-Term Exam', level: 'info',    ts: '2026-08-29 21:30:15' },
  { id: 4, action: 'Proctoring Violation',actor: 'student1@gmail.com',        role: 'student_school', detail: 'Tab switch detected during exam #1', level: 'warning', ts: '2026-08-29 21:15:44' },
  { id: 5, action: 'Doubt Answered',      actor: 'rohit.teacher@skillnex.com',role: 'teacher',        detail: 'Answered doubt #3 for student', level: 'info',    ts: '2026-08-29 20:55:12' },
  { id: 6, action: 'Exam Submitted',      actor: 'student@skillnex.com',      role: 'student_self',   detail: 'Submitted: Mathematics Mid-Term. Score: 47', level: 'success', ts: '2026-08-29 20:30:00' },
  { id: 7, action: 'User Registered',     actor: 'system',                    role: 'system',         detail: 'New student_school account created', level: 'info', ts: '2026-08-29 19:00:00' },
  { id: 8, action: 'AI Note Generated',   actor: 'student@skillnex.com',      role: 'student_self',   detail: 'AI notes generated for: Quadratic Equations', level: 'info', ts: '2026-08-29 18:45:33' },
  { id: 9, action: 'Login Failed',        actor: 'unknown@example.com',       role: 'unknown',        detail: 'Invalid credentials. Attempt blocked.', level: 'danger', ts: '2026-08-29 17:30:00' },
  { id: 10, action: 'Class Created',      actor: 'admin@sunrise.edu',         role: 'school_admin',   detail: 'Created: Class 10 - A in Sunrise International School', level: 'info', ts: '2026-08-28 15:00:00' },
]

const LEVEL_CONFIG = {
  success: { bg: 'rgba(5,150,105,0.1)',  color: '#059669', icon: CheckCircle2 },
  info:    { bg: 'rgba(8,145,178,0.1)',  color: '#0891B2', icon: Activity },
  warning: { bg: 'rgba(217,119,6,0.1)', color: '#D97706', icon: AlertTriangle },
  danger:  { bg: 'rgba(220,38,38,0.1)', color: '#DC2626', icon: Shield },
}

export default function AuditLogs() {
  const [filter, setFilter] = useState('all')

  const filtered = filter === 'all' ? AUDIT_LOGS : AUDIT_LOGS.filter(l => l.level === filter)

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title"><FileText size={24} /> Audit Logs</h1>
          <p className="page-subtitle">Platform-wide activity log for security and compliance monitoring.</p>
        </div>
      </div>

      {/* Level filters */}
      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', flexWrap: 'wrap' }}>
        {['all', 'success', 'info', 'warning', 'danger'].map(lvl => (
          <button key={lvl} className={filter === lvl ? 'btn-primary' : 'btn-secondary'}
            style={{ padding: '6px 16px', fontSize: '13px' }} onClick={() => setFilter(lvl)}>
            {lvl.charAt(0).toUpperCase() + lvl.slice(1)} {lvl !== 'all' && `(${AUDIT_LOGS.filter(l => l.level === lvl).length})`}
          </button>
        ))}
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
        {filtered.map(log => {
          const cfg = LEVEL_CONFIG[log.level] || LEVEL_CONFIG.info
          const LvlIcon = cfg.icon
          return (
            <div key={log.id} className="card" style={{ display: 'flex', alignItems: 'flex-start', gap: '14px', padding: '14px 18px' }}>
              <div style={{ width: '36px', height: '36px', borderRadius: 'var(--radius-sm)', background: cfg.bg, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0, marginTop: '2px' }}>
                <LvlIcon size={18} color={cfg.color} />
              </div>
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '4px', flexWrap: 'wrap' }}>
                  <span style={{ fontWeight: 700, fontSize: '14px', color: 'var(--text-main)' }}>{log.action}</span>
                  <span style={{ padding: '2px 8px', borderRadius: '99px', fontSize: '11px', fontWeight: 700, background: cfg.bg, color: cfg.color }}>
                    {log.level.toUpperCase()}
                  </span>
                </div>
                <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '6px' }}>{log.detail}</p>
                <div style={{ display: 'flex', gap: '14px', fontSize: '12px', color: 'var(--text-subtle)', flexWrap: 'wrap' }}>
                  <span style={{ display: 'flex', alignItems: 'center', gap: '4px' }}><User size={12} /> {log.actor}</span>
                  <span style={{ display: 'flex', alignItems: 'center', gap: '4px' }}><Activity size={12} /> {log.role}</span>
                  <span>{log.ts}</span>
                </div>
              </div>
            </div>
          )
        })}
      </div>
    </div>
  )
}
