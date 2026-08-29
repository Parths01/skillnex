import { useEffect, useState } from 'react'
import { useAuth } from '../context/AuthContext'
import {
  getNotifications, markNotificationRead, markAllNotificationsRead
} from '../services/apiService'
import {
  Bell, BellOff, CheckCheck, Clock, BookOpen,
  ClipboardList, AlertCircle, Info
} from 'lucide-react'
import toast from 'react-hot-toast'

const typeIcon = {
  exam:     ClipboardList,
  reminder: Clock,
  note:     BookOpen,
  alert:    AlertCircle,
  info:     Info,
}

const typeColor = {
  exam:     '#4F46E5',
  reminder: '#D97706',
  note:     '#16A34A',
  alert:    '#DC2626',
  info:     '#0EA5E9',
}

export default function NotificationsPage() {
  const { user } = useAuth()
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)

  const fetchNotifications = () => {
    if (!user?.id) return
    getNotifications(user.id)
      .then(r => setNotifications(r.data || []))
      .catch(() => {})
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    fetchNotifications()
  }, [user])

  const handleMarkRead = async (id) => {
    try {
      await markNotificationRead(id)
      setNotifications(prev => prev.map(n => n.id === id ? { ...n, isRead: true } : n))
    } catch {
      toast.error('Failed to mark as read')
    }
  }

  const handleMarkAll = async () => {
    try {
      await markAllNotificationsRead(user.id)
      setNotifications(prev => prev.map(n => ({ ...n, isRead: true })))
      toast.success('All notifications marked as read')
    } catch {
      toast.error('Failed')
    }
  }

  const unreadCount = notifications.filter(n => !n.isRead).length

  if (loading) return (
    <div className="page-loading"><div className="spinner" /><p>Loading notifications…</p></div>
  )

  return (
    <div className="page-container" style={{ maxWidth: '720px', margin: '0 auto' }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">
            <Bell size={26} />
            Notifications
          </h1>
          <p className="page-subtitle">
            {unreadCount > 0 ? `${unreadCount} unread notification${unreadCount > 1 ? 's' : ''}` : 'All caught up!'}
          </p>
        </div>
        {unreadCount > 0 && (
          <button className="btn-secondary" onClick={handleMarkAll}>
            <CheckCheck size={15} /> Mark all read
          </button>
        )}
      </div>

      {notifications.length === 0 ? (
        <div className="empty-state">
          <BellOff size={48} />
          <h3>No notifications yet</h3>
          <p>You'll see exam alerts, reminders and updates here</p>
        </div>
      ) : (
        <div className="notification-list">
          {notifications.map(notif => {
            const Icon = typeIcon[notif.type] || Info
            const color = typeColor[notif.type] || 'var(--primary)'
            return (
              <div
                key={notif.id}
                className={`notification-item ${notif.isRead ? 'notif-read' : 'notif-unread'}`}
                onClick={() => !notif.isRead && handleMarkRead(notif.id)}
              >
                <div className="notif-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}>
                  <Icon size={18} />
                </div>
                <div className="notif-body">
                  <div className="notif-title">{notif.title}</div>
                  <div className="notif-message">{notif.message}</div>
                  {notif.createdAt && (
                    <div className="notif-time">
                      <Clock size={11} />
                      {new Date(notif.createdAt).toLocaleString()}
                    </div>
                  )}
                </div>
                {!notif.isRead && <div className="notif-dot" />}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
