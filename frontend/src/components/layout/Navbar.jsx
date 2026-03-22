import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { BookOpen, Bell, LogOut, Menu, X } from 'lucide-react'
import { useState } from 'react'
import toast from 'react-hot-toast'

export default function Navbar({ onMenuToggle, menuOpen }) {
  const { user, userFullName, signOut } = useAuth()
  const navigate = useNavigate()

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
        {user ? (
          <>
            <button className="icon-btn" aria-label="Notifications">
              <Bell size={20} />
            </button>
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
