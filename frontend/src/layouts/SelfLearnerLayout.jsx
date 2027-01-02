import { createElement, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/auth-context'
import { useTheme } from '../context/theme-context'
import {
  LayoutDashboard, BookOpen, Brain, ClipboardList,
  HelpCircle, TrendingUp, Bell, ChevronRight, GraduationCap,
  Sparkles, LogOut, Sun, Moon, Menu, X, UserCircle, Files, Megaphone
} from 'lucide-react'

const NAV_GROUPS = [
  {
    label: 'Study',
    items: [
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/curriculum', label: 'Study Library', icon: BookOpen },
      { to: '/assistant', label: 'AI Chat', icon: Sparkles },
    ],
  },
  {
    label: 'Course resources',
    items: [
      { to: '/my-learning', label: 'Course Subjects', icon: BookOpen },
      { to: '/subjects', label: 'Subject Notes', icon: Brain },
      { to: '/student/materials', label: 'Shared Materials', icon: Files },
      { to: '/announcements', label: 'Announcements & Deadlines', icon: Megaphone },
    ],
  },
  {
    label: 'Practice & progress',
    items: [
      { to: '/assignments', label: 'Assignments', icon: ClipboardList },
      { to: '/doubts', label: 'Doubts & Teacher Help', icon: HelpCircle },
      { to: '/exams', label: 'Exams', icon: ClipboardList },
      { to: '/progress', label: 'My Progress', icon: TrendingUp },
    ],
  },
  {
    label: 'Account',
    items: [
      { to: '/profile', label: 'Profile', icon: UserCircle },
    ],
  },
]

export default function SelfLearnerLayout({ children }) {
  const { userFullName, signOut } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)

  const handleSignOut = () => { signOut(); navigate('/') }

  return (
    <div className="role-layout layout-self" data-sidebar={sidebarOpen ? 'open' : 'closed'}>
      {/* ── Top Navbar ── */}
      <header className="role-navbar">
        <div className="role-navbar-left">
          <button className="role-menu-btn" aria-label={sidebarOpen ? "Close navigation" : "Open navigation"} aria-expanded={sidebarOpen} onClick={() => setSidebarOpen(o => !o)}>
            {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
          <div className="role-brand">
            <GraduationCap size={22} />
            <span>Skillnex</span>
            <span className="role-badge self">Self Learner</span>
          </div>
        </div>
        <div className="role-navbar-right">
          <button className="role-icon-btn" onClick={toggleTheme} aria-label="Toggle theme" title="Toggle theme">
            {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <NavLink to="/notifications" aria-label="Notifications" className="role-icon-btn">
            <Bell size={18} />
          </NavLink>
          <NavLink to="/profile" className="role-avatar" aria-label="My profile">{(userFullName || 'S')[0].toUpperCase()}</NavLink>
        </div>
      </header>

      <div className="role-body">
        {/* ── Sidebar ── */}
        <aside className={`role-sidebar sidebar-self ${sidebarOpen ? 'open' : ''}`}>
          <div className="sidebar-profile">
            <div className="sidebar-avatar-lg">{(userFullName || 'S')[0].toUpperCase()}</div>
            <div>
              <div className="sidebar-user-name">{userFullName}</div>
              <div className="sidebar-user-role">Self Learner</div>
            </div>
          </div>

          <nav className="role-nav" aria-label="Student navigation">
            {NAV_GROUPS.map(group => (
              <div key={group.label} className="nav-group">
                <div className="nav-group-label">{group.label}</div>
                {group.items.map(item => (
                  <NavLink
                    key={item.to} to={item.to} end={item.to === '/dashboard'}
                    className={({ isActive }) => `role-nav-link ${isActive ? 'active' : ''}`}
                    onClick={() => setSidebarOpen(false)}
                  >
                    {createElement(item.icon, { size: 17 })}
                    <span>{item.label}</span>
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

        {/* ── Overlay for mobile ── */}
        {sidebarOpen && <div className="sidebar-overlay" onClick={() => setSidebarOpen(false)} />}

        {/* ── Main content ── */}
        <main className="role-main">
          {children || <Outlet />}
        </main>
      </div>
      <nav className="studio-mobile-nav" aria-label="Quick navigation">
        {[
          { to: '/dashboard', label: 'Home', icon: LayoutDashboard },
          { to: '/curriculum', label: 'Library', icon: BookOpen },
          { to: '/assistant', label: 'AI chat', icon: Sparkles },
          { to: '/exams', label: 'Exams', icon: ClipboardList },
          { to: '/progress', label: 'Progress', icon: TrendingUp },
        ].map(({ to, label, icon }) => (
          <NavLink key={to} to={to} end={to === '/dashboard'} onClick={() => setSidebarOpen(false)}>
            {createElement(icon, { size: 20 })}
            <span>{label}</span>
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
