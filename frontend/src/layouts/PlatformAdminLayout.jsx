import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useTheme } from '../context/ThemeContext'
import {
  LayoutDashboard, Building2, Users, BookOpen, ClipboardList,
  BarChart2, Bell, LogOut, Menu, X, ChevronRight, Sun, Moon,
  Shield, Activity, Settings, FileText, Cpu, Zap
} from 'lucide-react'

const NAV_GROUPS = [
  {
    label: 'PLATFORM',
    items: [
      { to: '/dashboard',        label: 'Platform Overview',  icon: LayoutDashboard },
      { to: '/system',           label: 'System Monitor',     icon: Activity },
    ]
  },
  {
    label: 'INSTITUTIONS',
    items: [
      { to: '/all-schools',      label: 'Schools',            icon: Building2 },
    ]
  },
  {
    label: 'USERS',
    items: [
      { to: '/all-users',        label: 'All Users',          icon: Users },
    ]
  },
  {
    label: 'ACADEMICS',
    items: [
      { to: '/subjects',         label: 'Subjects',           icon: BookOpen },
      { to: '/exams',            label: 'Exams',              icon: ClipboardList },
    ]
  },
  {
    label: 'AI & ANALYTICS',
    items: [
      { to: '/assistant',        label: 'AI Usage',           icon: Zap },
      { to: '/platform-analytics', label: 'Analytics',        icon: BarChart2 },
    ]
  },
  {
    label: 'SYSTEM',
    items: [
      { to: '/audit-logs',       label: 'Audit Logs',         icon: FileText },
      { to: '/notifications',    label: 'Notifications',      icon: Bell },
    ]
  },
]

export default function PlatformAdminLayout({ children }) {
  const { userFullName, signOut } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)

  const handleSignOut = () => { signOut(); navigate('/') }

  return (
    <div className="role-layout layout-platform" data-sidebar={sidebarOpen ? 'open' : 'closed'}>
      <header className="role-navbar">
        <div className="role-navbar-left">
          <button className="role-menu-btn" onClick={() => setSidebarOpen(o => !o)}>
            {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
          <div className="role-brand">
            <Shield size={22} />
            <span>Skillnex</span>
            <span className="role-badge platform">Platform Admin</span>
          </div>
        </div>
        <div className="role-navbar-right">
          <button className="role-icon-btn" onClick={toggleTheme} title="Toggle theme">
            {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <NavLink to="/notifications" className="role-icon-btn"><Bell size={18} /></NavLink>
          <div className="role-avatar platform">{(userFullName || 'P')[0].toUpperCase()}</div>
        </div>
      </header>

      <div className="role-body">
        <aside className={`role-sidebar sidebar-platform ${sidebarOpen ? 'open' : ''}`}>
          <div className="sidebar-profile">
            <div className="sidebar-avatar-lg platform">{(userFullName || 'P')[0].toUpperCase()}</div>
            <div>
              <div className="sidebar-user-name">{userFullName}</div>
              <div className="sidebar-user-role">Platform Administrator</div>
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
