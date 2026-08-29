// Reusable KPI stat card used across all role dashboards
export default function StatCard({ label, value, sub, icon: Icon, color = '#4F46E5', loading = false }) {
  return (
    <div className="stat-card">
      <div className="stat-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}>
        {Icon && <Icon size={22} />}
      </div>
      <div className="stat-body">
        <div className="stat-value">{loading ? '…' : value}</div>
        <div className="stat-label">{label}</div>
        {sub && <div className="stat-sub">{sub}</div>}
      </div>
    </div>
  )
}
