import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import { useTheme } from '../../context/theme-context'
import { BookOpen, Bell, LogOut, Menu, X, Sun, Moon } from 'lucide-react'
import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { getUnreadCount } from '../../services/apiService'

export default function Navbar({ onMenuToggle, menuOpen }) {
  const { user, userFullName, signOut } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const navigate = useNavigate()
  const [unread, setUnread] = useState(0)

  useEffect(() => {
    if (!user?.id) return
    getUnreadCount(user.id)
      .then(r => setUnread(r.data?.count || 0))
      .catch(() => {})
    const interval = setInterval(() => {
      getUnreadCount(user.id)
        .then(r => setUnread(r.data?.count || 0))
        .catch(() => {})
    }, 30000)
    return () => clearInterval(interval)
  }, [user])

  const handleSignOut = async () => {
    await signOut()
    toast.success('Signed out')
    navigate('/')
  }

  return (
    <nav className="navbar">
      <div className="navbar-left">
        <button className="menu-toggle" onClick={onMenuToggle} aria-label="Toggle menu">
          {menuOpen ? <X size={22} /> : <Menu size={22} />}
        </button>
        <Link to="/dashboard" className="navbar-brand">
          <BookOpen size={24} />
          <span>Skillnex</span>
        </Link>
      </div>

      <div className="navbar-right">
        {/* ── Dark / Light mode toggle ── */}
        <button
          className="theme-toggle"
          onClick={toggleTheme}
          aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          title={theme === 'dark' ? 'Light mode' : 'Dark mode'}
        >
          {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
        </button>

        {user ? (
          <>
            <Link to="/notifications" className="icon-btn" aria-label="Notifications" style={{ position: 'relative' }}>
              <Bell size={20} />
              {unread > 0 && (
                <span className="notif-dot">{unread > 9 ? '9+' : unread}</span>
              )}
            </Link>
            <div className="user-avatar-chip">
              <div className="avatar-circle">{(userFullName || 'U')[0].toUpperCase()}</div>
              <span className="user-name">{userFullName}</span>
            </div>
            <button className="icon-btn danger" onClick={handleSignOut} aria-label="Sign out">
              <LogOut size={20} />
            </button>
          </>
        ) : (
          <Link to="/login" className="btn-primary-sm">Sign In</Link>
        )}
      </div>
    </nav>
  )
}
