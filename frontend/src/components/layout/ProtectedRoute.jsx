import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../../context/auth-context'
import toast from 'react-hot-toast'
import { useEffect, useRef } from 'react'

export default function ProtectedRoute({ allowedRoles, children }) {
  const { user, userRole, loading } = useAuth()
  const notifiedRef = useRef(false)

  const isAuthorized = !allowedRoles || (userRole && allowedRoles.includes(userRole))

  useEffect(() => {
    if (!loading && user && allowedRoles && !isAuthorized && !notifiedRef.current) {
      toast.error(`Access restricted: Your role (${(userRole || '').replace(/_/g, ' ')}) cannot access this section.`)
      notifiedRef.current = true
    }
  }, [loading, user, allowedRoles, isAuthorized, userRole])

  if (loading) {
    return (
      <div className="page-loading">
        <div className="spinner" />
        <p>Verifying authentication…</p>
      </div>
    )
  }

  if (!user) return <Navigate to="/login" replace />

  if (!isAuthorized) {
    return <Navigate to="/dashboard" replace />
  }

  return children ? children : <Outlet />
}
