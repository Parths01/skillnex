import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import {
  LayoutDashboard, BookOpen, MessageSquare, HelpCircle,
  GraduationCap, ChevronRight, ClipboardList, Bell,
  Building2, LogOut
} from 'lucide-react'

const studentLinks = [
  { to: '/dashboard',      label: 'Dashboard',      icon: LayoutDashboard },
  { to: '/subjects',       label: 'Subjects',       icon: BookOpen },
  { to: '/exams',          label: 'Exams',          icon: ClipboardList },
  { to: '/assistant',      label: 'AI Assistant',   icon: MessageSquare },
  { to: '/doubts',         label: 'My Doubts',      icon: HelpCircle },
  { to: '/notifications',  label: 'Notifications',  icon: Bell },
]

const teacherLinks = [
  { to: '/dashboard',      label: 'Dashboard',      icon: LayoutDashboard },
  { to: '/subjects',       label: 'Assigned Courses', icon: BookOpen },
  { to: '/exams',          label: 'Examinations',   icon: ClipboardList },
  { to: '/doubts',         label: 'Student Doubts', icon: HelpCircle },
  { to: '/assistant',      label: 'AI Assistant',   icon: MessageSquare },
  { to: '/notifications',  label: 'Notifications',  icon: Bell },
]

const adminLinks = [
  { to: '/dashboard',      label: 'Dashboard',      icon: LayoutDashboard },
  { to: '/school-admin',   label: 'School Admin',   icon: Building2 },
  { to: '/subjects',       label: 'Curriculum',     icon: BookOpen },
  { to: '/exams',          label: 'Examinations',   icon: ClipboardList },
  { to: '/doubts',         label: 'Doubt Hub',      icon: HelpCircle },
  { to: '/assistant',      label: 'AI Assistant',   icon: MessageSquare },
  { to: '/notifications',  label: 'Notifications',  icon: Bell },
]

function getLinks(role) {
  if (role === 'teacher') return teacherLinks
  if (role === 'school_admin' || role === 'platform_admin') return adminLinks
  return studentLinks
}

export default function Sidebar({ open }) {
  const { userRole, userFullName, signOut } = useAuth()
  const navigate = useNavigate()
  const links = getLinks(userRole)

  const handleSignOut = async () => {
    await signOut()
    navigate('/')
  }

  return (
    <aside className={`sidebar ${open ? 'sidebar-open' : ''}`} onClick={e => e.stopPropagation()}>
      <div className="sidebar-role-badge">
        <GraduationCap size={16} />
        <span>{(userRole || 'student').replace(/_/g, ' ')}</span>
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

      <div className="sidebar-footer">
        <div className="sidebar-user-name">{userFullName}</div>
        <button className="sidebar-signout" onClick={handleSignOut}>
          <LogOut size={15} />
          <span>Sign Out</span>
        </button>
      </div>
    </aside>
  )
}
