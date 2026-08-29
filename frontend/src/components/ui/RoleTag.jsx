const ROLE_LABELS = {
  student_self:    { label: 'Self Learner',    color: '#4F46E5', bg: 'rgba(79,70,229,0.12)' },
  student_school:  { label: 'School Student',  color: '#0891B2', bg: 'rgba(8,145,178,0.12)' },
  teacher:         { label: 'Teacher',         color: '#059669', bg: 'rgba(5,150,105,0.12)' },
  school_admin:    { label: 'School Admin',    color: '#D97706', bg: 'rgba(217,119,6,0.12)' },
  platform_admin:  { label: 'Platform Admin',  color: '#7C3AED', bg: 'rgba(124,58,237,0.12)' },
}

export default function RoleTag({ role }) {
  const cfg = ROLE_LABELS[role] || { label: role, color: '#6B7280', bg: 'rgba(107,114,128,0.12)' }
  return (
    <span style={{
      display: 'inline-flex', alignItems: 'center', gap: '4px',
      padding: '3px 10px', borderRadius: '99px',
      fontSize: '11px', fontWeight: 700, letterSpacing: '0.03em',
      color: cfg.color, background: cfg.bg,
      border: `1px solid ${cfg.color}30`,
    }}>
      {cfg.label}
    </span>
  )
}
