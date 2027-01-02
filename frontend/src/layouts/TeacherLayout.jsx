import { createElement, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/auth-context'
import { useTheme } from '../context/theme-context'
import {
  LayoutDashboard, BookOpen, Brain, ClipboardList,
  BarChart2, HelpCircle, Bell, LogOut, Menu, X,
  ChevronRight, Sun, Moon, PenSquare, Users, GraduationCap, CalendarDays, Megaphone, Files
} from 'lucide-react'

const NAV_GROUPS = [
  {
    label: 'Teaching',
    items: [
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/subjects', label: 'My Subjects', icon: BookOpen },
      { to: '/classes', label: 'My Classes & Rosters', icon: Users },
      { to: '/planner', label: 'Lesson Planner', icon: CalendarDays },
      { to: '/teacher/materials', label: 'Shared Materials', icon: Files },
      { to: '/curriculum', label: 'Study Library', icon: BookOpen },
    ],
  },
  {
    label: 'Assessment',
    items: [
      { to: '/question-bank', label: 'Question Bank', icon: PenSquare },
      { to: '/assignments', label: 'Assignments', icon: ClipboardList },
      { to: '/exams', label: 'Exams', icon: ClipboardList },
      { to: '/analytics', label: 'Student Analytics', icon: BarChart2 },
    ],
  },
  {
    label: 'Learner support',
    items: [
      { to: '/announcements', label: 'Announcements & Deadlines', icon: Megaphone },
      { to: '/doubts', label: 'Student Doubts', icon: HelpCircle },
      { to: '/assistant', label: 'AI Study Workspace', icon: Brain },
    ],
  },
]

export default function TeacherLayout({ children }) {
  const { userFullName, signOut } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)

  const handleSignOut = () => { signOut(); navigate('/') }

  return (
    <div className="role-layout layout-teacher" data-sidebar={sidebarOpen ? 'open' : 'closed'}>
      <header className="role-navbar">
        <div className="role-navbar-left">
          <button className="role-menu-btn" aria-label={sidebarOpen ? "Close navigation" : "Open navigation"} aria-expanded={sidebarOpen} onClick={() => setSidebarOpen(o => !o)}>
            {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
          <div className="role-brand">
            <GraduationCap size={22} />
            <span>Skillnex</span>
            <span className="role-badge teacher">Teacher</span>
          </div>
        </div>
        <div className="role-navbar-right">
          <button className="role-icon-btn" onClick={toggleTheme} title="Toggle theme" aria-label="Toggle theme">
            {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <NavLink to="/notifications" className="role-icon-btn" aria-label="Notifications"><Bell size={18} /></NavLink>
          <div className="role-avatar teacher">{(userFullName || 'T')[0].toUpperCase()}</div>
        </div>
      </header>

      <div className="role-body">
        <aside className={`role-sidebar sidebar-teacher ${sidebarOpen ? 'open' : ''}`}>
          <div className="sidebar-profile">
            <div className="sidebar-avatar-lg teacher">{(userFullName || 'T')[0].toUpperCase()}</div>
            <div>
              <div className="sidebar-user-name">{userFullName}</div>
              <div className="sidebar-user-role">Teacher</div>
            </div>
          </div>

          <nav className="role-nav" aria-label="Teacher navigation">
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

        {sidebarOpen && <div className="sidebar-overlay" onClick={() => setSidebarOpen(false)} />}

        <main className="role-main">
          {children || <Outlet />}
        </main>
      </div>
      <nav className="studio-mobile-nav" aria-label="Teacher quick navigation">
        {[
          { to: '/dashboard', label: 'Home', icon: LayoutDashboard },
          { to: '/subjects', label: 'Subjects', icon: BookOpen },
          { to: '/classes', label: 'Classes', icon: Users },
          { to: '/exams', label: 'Exams', icon: ClipboardList },
          { to: '/doubts', label: 'Doubts', icon: HelpCircle },
        ].map(({ to, label, icon }) => (
          <NavLink key={to} to={to} end={to === '/dashboard'} onClick={() => setSidebarOpen(false)}>
            {createElement(icon, { size: 20 })}<span>{label}</span>
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
