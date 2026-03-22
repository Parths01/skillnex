import { useAuth } from '../context/AuthContext'
import { BookOpen, MessageSquare, HelpCircle, TrendingUp, ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'

function StudentDashboard({ name }) {
  const quickLinks = [
    { to: '/subjects',   icon: BookOpen,      label: 'Browse Subjects', color: '#7c3aed' },
    { to: '/assistant',  icon: MessageSquare, label: 'AI Assistant',   color: '#0ea5e9' },
    { to: '/doubts',     icon: HelpCircle,    label: 'Ask a Doubt',    color: '#10b981' },
  ]
  return (
    <div className="dashboard-content">
      <div className="dashboard-hero">
        <h1>Hello, {name?.split(' ')[0]} 👋</h1>
        <p>What would you like to learn today?</p>
      </div>
      <div className="quick-links">
        {quickLinks.map(({ to, icon: Icon, label, color }) => (
          <Link key={to} to={to} className="quick-card" style={{ '--card-color': color }}>
            <Icon size={28} />
            <span>{label}</span>
            <ArrowRight size={16} className="quick-arrow" />
          </Link>
        ))}
      </div>
      <div className="dashboard-tips">
        <div className="tip-card">
          <TrendingUp size={20} />
          <div>
            <h4>Tip of the day</h4>
            <p>Use the AI Assistant to quiz yourself on topics you've studied — active recall boosts retention by 50%!</p>
          </div>
        </div>
      </div>
    </div>
  )
}

function TeacherDashboard({ name }) {
  return (
    <div className="dashboard-content">
      <div className="dashboard-hero">
        <h1>Welcome, {name?.split(' ')[0]} 👋</h1>
        <p>Manage your subjects and help students learn.</p>
      </div>
      <div className="quick-links">
        <Link to="/subjects" className="quick-card" style={{ '--card-color': '#7c3aed' }}>
          <BookOpen size={28} />
          <span>My Subjects</span>
          <ArrowRight size={16} className="quick-arrow" />
        </Link>
        <Link to="/assistant" className="quick-card" style={{ '--card-color': '#0ea5e9' }}>
          <MessageSquare size={28} />
          <span>AI Assistant</span>
          <ArrowRight size={16} className="quick-arrow" />
        </Link>
      </div>
    </div>
  )
}

export default function DashboardPage() {
  const { userRole, userFullName } = useAuth()

  if (userRole === 'teacher') return <TeacherDashboard name={userFullName} />
  return <StudentDashboard name={userFullName} />
}
