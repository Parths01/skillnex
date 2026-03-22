import { NavLink } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import {
  LayoutDashboard, BookOpen, MessageSquare, HelpCircle,
  GraduationCap, ChevronRight
} from 'lucide-react'

const studentLinks = [
  { to: '/dashboard',  label: 'Dashboard',  icon: LayoutDashboard },
  { to: '/subjects',   label: 'Subjects',   icon: BookOpen },
  { to: '/assistant',  label: 'AI Assistant', icon: MessageSquare },
  { to: '/doubts',     label: 'My Doubts',  icon: HelpCircle },
]

const teacherLinks = [
  { to: '/dashboard',  label: 'Dashboard',  icon: LayoutDashboard },
  { to: '/subjects',   label: 'Subjects',   icon: BookOpen },
  { to: '/assistant',  label: 'AI Assistant', icon: MessageSquare },
]

const adminLinks = [
  { to: '/dashboard',  label: 'Dashboard',  icon: LayoutDashboard },
  { to: '/subjects',   label: 'Subjects',   icon: BookOpen },
  { to: '/assistant',  label: 'AI Assistant', icon: MessageSquare },
  { to: '/doubts',     label: 'Doubts',     icon: HelpCircle },
]

function getLinks(role) {
  if (role === 'teacher') return teacherLinks
  if (role === 'school_admin' || role === 'platform_admin') return adminLinks
  return studentLinks
}

export default function Sidebar({ open }) {
  const { userRole } = useAuth()
  const links = getLinks(userRole)

  return (
    <aside className={`sidebar ${open ? 'sidebar-open' : ''}`}>
      <div className="sidebar-role-badge">
        <GraduationCap size={16} />
        <span>{userRole.replace('_', ' ')}</span>
      </div>

      <nav className="sidebar-nav">
        {links.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
          >
            <Icon size={18} />
            <span>{label}</span>
            <ChevronRight size={14} className="chevron" />
          </NavLink>
        ))}
      </nav>
    </aside>
  )
}
