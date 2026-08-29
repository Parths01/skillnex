import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useTheme } from '../context/ThemeContext'
import {
  LayoutDashboard, Users, BookOpen, ClipboardList, BarChart2,
  Bell, LogOut, Menu, X, ChevronRight, Sun, Moon, Building2,
  GraduationCap, Settings, Megaphone, Layers
} from 'lucide-react'

const NAV_GROUPS = [
  {
    label: 'OVERVIEW',
    items: [
      { to: '/dashboard',        label: 'Dashboard',          icon: LayoutDashboard },
      { to: '/school-overview',  label: 'School Overview',    icon: Building2 },
    ]
  },
  {
    label: 'PEOPLE',
    items: [
      { to: '/manage-students',  label: 'Students',           icon: Users },
      { to: '/manage-teachers',  label: 'Teachers',           icon: GraduationCap },
    ]
  },
  {
    label: 'ACADEMICS',
    items: [
      { to: '/school-admin',     label: 'Classes',            icon: Layers },
      { to: '/subjects',         label: 'Subjects',           icon: BookOpen },
      { to: '/exams',            label: 'Examinations',       icon: ClipboardList },
    ]
  },
  {
    label: 'INSIGHTS',
    items: [
      { to: '/school-analytics', label: 'Analytics',          icon: BarChart2 },
    ]
  },
  {
    label: 'COMMUNICATIONS',
    items: [
      { to: '/notifications',    label: 'Notifications',      icon: Bell },
    ]
  },
]

export default function SchoolAdminLayout({ children }) {
  const { userFullName, signOut } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)

  const handleSignOut = () => { signOut(); navigate('/') }

  return (
    <div className="role-layout layout-school-admin" data-sidebar={sidebarOpen ? 'open' : 'closed'}>
      <header className="role-navbar">
        <div className="role-navbar-left">
          <button className="role-menu-btn" onClick={() => setSidebarOpen(o => !o)}>
            {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
          <div className="role-brand">
            <Building2 size={22} />
            <span>Skillnex</span>
            <span className="role-badge school-admin">School Admin</span>
          </div>
        </div>
        <div className="role-navbar-right">
          <button className="role-icon-btn" onClick={toggleTheme} title="Toggle theme">
            {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <NavLink to="/notifications" className="role-icon-btn"><Bell size={18} /></NavLink>
          <div className="role-avatar admin">{(userFullName || 'A')[0].toUpperCase()}</div>
        </div>
      </header>

      <div className="role-body">
        <aside className={`role-sidebar sidebar-school-admin ${sidebarOpen ? 'open' : ''}`}>
          <div className="sidebar-profile">
            <div className="sidebar-avatar-lg admin">{(userFullName || 'A')[0].toUpperCase()}</div>
            <div>
              <div className="sidebar-user-name">{userFullName}</div>
              <div className="sidebar-user-role">School Administrator</div>
            </div>
          </div>

          <nav className="role-nav">
            {NAV_GROUPS.map(group => (
              <div key={group.label} className="nav-group">
                <div className="nav-group-label">{group.label}</div>
                {group.items.map(({ to, label, icon: Icon }) => (
                  <NavLink
                    key={to} to={to} end={to === '/dashboard'}
                    className={({ isActive }) => `role-nav-link ${isActive ? 'active' : ''}`}
                    onClick={() => setSidebarOpen(false)}
                  >
                    <Icon size={17} />
                    <span>{label}</span>
                    <ChevronRight size={13} className="nav-chevron" />
                  </NavLink>
                ))}
              </div>
            ))}
          </nav>

          <div className="sidebar-footer-actions">
            <button className="sidebar-signout-btn" onClick={handleSignOut}>
              <LogOut size={16} /> Sign Out
            </button>
          </div>
        </aside>

        {sidebarOpen && <div className="sidebar-overlay" onClick={() => setSidebarOpen(false)} />}

        <main className="role-main">
          {children || <Outlet />}
        </main>
      </div>
    </div>
  )
}
