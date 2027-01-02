import { useCallback, useEffect, useMemo, useState } from 'react'
import { useAuth } from '../context/auth-context'
import {
  getNotifications, getUnreadCount, markNotificationRead, markAllNotificationsRead,
  getNotificationRecipients, createNotification
} from '../services/apiService'
import {
  Bell, BellOff, CheckCheck, Clock, BookOpen,
  ClipboardList, AlertCircle, Info, Send, Search, Users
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
  const { user, userRole } = useAuth()
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)
  const [inboxError, setInboxError] = useState(false)
  const [recipientError, setRecipientError] = useState(false)
  const [unreadCount, setUnreadCount] = useState(0)
  const [page, setPage] = useState(0)
  const [pageInfo, setPageInfo] = useState(null)
  const [marking, setMarking] = useState(false)
  const [recipients, setRecipients] = useState([])
  const [recipientSearch, setRecipientSearch] = useState('')
  const [recipientRole, setRecipientRole] = useState('all')
  const [selectedUserIds, setSelectedUserIds] = useState([])
  const [title, setTitle] = useState('')
  const [message, setMessage] = useState('')
  const [type, setType] = useState('info')
  const [sending, setSending] = useState(false)
  const isAdmin = userRole === 'admin'

  const fetchNotifications = useCallback(async () => {
    if (!user?.id) return
    setLoading(true)
    setInboxError(false)
    try {
      const [response, count] = await Promise.all([getNotifications(user.id, { page, size: 20 }), getUnreadCount(user.id)])
      setNotifications(Array.isArray(response.data) ? response.data : response.data?.content || [])
      setPageInfo(response.page || (response.data?.content ? response.data : null))
      setUnreadCount(count.data.unreadCount)
    } catch {
      setInboxError(true)
    } finally { setLoading(false) }
  }, [user?.id, page])

  useEffect(() => {
    fetchNotifications()
  }, [fetchNotifications])

  useEffect(() => {
    if (!isAdmin) return
    getNotificationRecipients()
      .then(response => setRecipients(response.data || []))
      .catch(() => setRecipientError(true))
  }, [isAdmin])

  const filteredRecipients = useMemo(() => recipients.filter(recipient => {
    const matchesRole = recipientRole === 'all' || recipient.role === recipientRole
    const search = recipientSearch.trim().toLowerCase()
    const matchesSearch = !search
      || recipient.fullName?.toLowerCase().includes(search)
      || recipient.email?.toLowerCase().includes(search)
    return matchesRole && matchesSearch
  }), [recipients, recipientRole, recipientSearch])

  const handleSelectAllVisible = (checked) => {
    const visibleIds = filteredRecipients.map(recipient => recipient.id)
    setSelectedUserIds(current => checked
      ? [...new Set([...current, ...visibleIds])]
      : current.filter(id => !visibleIds.includes(id)))
  }

  const handleSendNotification = async (event) => {
    event.preventDefault()
    if (selectedUserIds.length === 0 || selectedUserIds.length > 500) {
      toast.error('Select between 1 and 500 recipients')
      return
    }

    setSending(true)
    try {
      const response = await createNotification({
        userIds: selectedUserIds,
        title: title.trim(),
        message: message.trim(),
        type,
      })
      toast.success(`Notification sent to ${response.data.length} user${response.data.length === 1 ? '' : 's'}`)
      setTitle('')
      setMessage('')
      setSelectedUserIds([])
      await fetchNotifications()
    } catch (error) {
      toast.error(error.response?.data?.message || 'Failed to send notification')
    } finally {
      setSending(false)
    }
  }

  const handleMarkRead = async (id) => {
    if (marking) return
    setMarking(true)
    try {
      await markNotificationRead(id)
      await fetchNotifications()
    } catch {
      toast.error('Failed to mark as read')
    } finally { setMarking(false) }
  }

  const handleMarkAll = async () => {
    if (marking) return
    setMarking(true)
    try {
      await markAllNotificationsRead(user.id)
      await fetchNotifications()
      toast.success('All notifications marked as read')
    } catch {
      toast.error('Failed to mark notifications as read')
    } finally { setMarking(false) }
  }

  if (loading) return (
    <div className="page-loading"><div className="spinner" /><p>Loading notifications…</p></div>
  )

  return (
    <div className={`page-container notifications-page ${isAdmin ? 'notifications-page-admin' : ''}`}>
      <div className="page-header">
        <div className="notifications-page-heading">
          <span className="notifications-page-icon"><Bell size={20} /></span>
          <div>
          <h1 className="page-title">
            Notifications
          </h1>
          <p className="page-subtitle">
            {inboxError ? 'Inbox temporarily unavailable' : unreadCount > 0 ? `${unreadCount} unread notification${unreadCount > 1 ? 's' : ''}` : 'All caught up!'}
          </p>
          </div>
        </div>
        <button type="button" className="btn-secondary" onClick={fetchNotifications} disabled={marking}>Refresh</button>
        {!inboxError && unreadCount > 0 && (
          <button className="btn-secondary notifications-mark-all" onClick={handleMarkAll} disabled={marking}>
            <CheckCheck size={15} /> Mark all read
          </button>
        )}
      </div>

      {isAdmin && (
        <section className="notification-composer">
          <div className="notification-composer-heading">
            <span className="notification-composer-icon"><Send size={18} /></span>
            <div>
              <h2>Compose announcement</h2>
              <p>Write a message and choose exactly who should receive it.</p>
            </div>
            <span className="notification-admin-badge">ADMIN</span>
          </div>

          <form onSubmit={handleSendNotification}>
            <div className="notification-composer-grid">
              <div className="notification-compose-fields">
                <div className="form-group">
                  <label htmlFor="notification-title">Title</label>
                  <input
                    id="notification-title"
                    className="notification-input"
                    placeholder="e.g. Important schedule update"
                    value={title}
                    onChange={event => setTitle(event.target.value)}
                    maxLength={255}
                    required
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="notification-message">Message</label>
                  <textarea
                    id="notification-message"
                    className="notification-input notification-message-input"
                    placeholder="Write a clear message for your audience…"
                    value={message}
                    onChange={event => setMessage(event.target.value)}
                    maxLength={1000}
                    rows={5}
                    required
                  />
                  <span className="notification-character-count">{message.length}/1000</span>
                </div>
                <div className="form-group">
                  <label htmlFor="notification-type">Category</label>
                  <select id="notification-type" className="notification-input" value={type} onChange={event => setType(event.target.value)}>
                    <option value="info">Information</option>
                    <option value="reminder">Reminder</option>
                    <option value="alert">Alert</option>
                    <option value="exam">Exam</option>
                    <option value="note">Learning</option>
                  </select>
                </div>
                <div className="notification-preview">
                  <span className={`notification-preview-dot notification-preview-${type}`} />
                  <div>
                    <span className="notification-preview-label">PREVIEW</span>
                    <strong>{title.trim() || 'Your notification title'}</strong>
                    <p>{message.trim() || 'Your message will appear here for recipients.'}</p>
                  </div>
                </div>
              </div>

              <div className="notification-recipient-panel">
                <div className="notification-recipient-heading">
                  <div>
                    <h3>Recipients</h3>
                    <p>Only active accounts are shown.</p>
                  </div>
                  <span className="notification-selected-count">{selectedUserIds.length} selected</span>
                </div>
                <div className="notification-recipient-filters">
                  <div className="notification-search">
                    <Search size={16} aria-hidden="true" />
                    <input
                      className="notification-input"
                      aria-label="Search users"
                      placeholder="Search name or email"
                      value={recipientSearch}
                      onChange={event => setRecipientSearch(event.target.value)}
                    />
                  </div>
                  <select
                    className="notification-input"
                    aria-label="Filter recipients by role"
                    value={recipientRole}
                    onChange={event => setRecipientRole(event.target.value)}
                  >
                    <option value="all">All roles</option>
                    <option value="student">Students</option>
                    <option value="teacher">Teachers</option>
                    <option value="admin">Admins</option>
                  </select>
                </div>

                <div className="notification-recipient-list">
                  {recipientError && <p role="alert">Could not load recipients. Refresh before sending.</p>}
                  <label className="notification-recipient-select-all">
                    <input
                      type="checkbox"
                      checked={filteredRecipients.length > 0 && filteredRecipients.every(recipient => selectedUserIds.includes(recipient.id))}
                      onChange={event => handleSelectAllVisible(event.target.checked)}
                    />
                    <span>Select all shown</span>
                    <span className="notification-visible-count">{filteredRecipients.length}</span>
                  </label>
                  {filteredRecipients.map(recipient => (
                    <label key={recipient.id} className={`notification-recipient-row ${selectedUserIds.includes(recipient.id) ? 'selected' : ''}`}>
                      <input
                        type="checkbox"
                        checked={selectedUserIds.includes(recipient.id)}
                        onChange={event => setSelectedUserIds(current => event.target.checked
                          ? [...current, recipient.id]
                          : current.filter(id => id !== recipient.id))}
                      />
                      <span className="notification-recipient-avatar">
                        {(recipient.fullName || recipient.email || '?')[0].toUpperCase()}
                      </span>
                      <span className="notification-recipient-details">
                        <strong>{recipient.fullName || recipient.email}</strong>
                        <span>{recipient.email}</span>
                      </span>
                      <span className={`notification-role-tag role-${recipient.role}`}>{recipient.role?.replace(/_/g, ' ')}</span>
                    </label>
                  ))}
                  {filteredRecipients.length === 0 && (
                    <div className="notification-recipient-empty">
                      <Users size={22} />
                      <span>No users match your search.</span>
                    </div>
                  )}
                </div>
              </div>
            </div>

            <div className="notification-composer-footer">
              <span>{selectedUserIds.length > 0 ? `Ready to notify ${selectedUserIds.length} user${selectedUserIds.length === 1 ? '' : 's'}` : 'Select at least one recipient to continue'}</span>
              <button className="btn-primary notification-send-button" type="submit" disabled={sending || recipientError || selectedUserIds.length === 0 || selectedUserIds.length > 500}>
                <Send size={15} /> {sending ? 'Sending…' : 'Send notification'}
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="notification-inbox">
        <div className="notification-inbox-heading">
          <div>
            <h2>Your inbox</h2>
            <p>{pageInfo?.totalElements ?? notifications.length} notification{(pageInfo?.totalElements ?? notifications.length) === 1 ? '' : 's'} sent to your account</p>
          </div>
        </div>
        {inboxError ? <p role="alert">Could not retrieve notifications. Try refreshing.</p> : notifications.length === 0 ? (
          <div className="notification-empty-state">
            <span><BellOff size={22} /></span>
            <div>
              <h3>No notifications yet</h3>
              <p>Updates and announcements sent to you will appear here.</p>
            </div>
          </div>
        ) : (
          <div className="notification-list">
            {notifications.map(notif => {
              const Icon = typeIcon[notif.type] || Info
              const color = typeColor[notif.type] || 'var(--primary)'
              return (
                <button
                  key={notif.id}
                  type="button"
                  className={`notification-item ${notif.isRead ? 'notif-read' : 'notif-unread'}`}
                  onClick={() => !notif.isRead && handleMarkRead(notif.id)} disabled={marking}
                  aria-label={`${notif.isRead ? 'Read' : 'Mark as read'}: ${notif.title}`}
                >
                  <span className="notif-icon-wrap" style={{ backgroundColor: 'var(--bg-section)', color }}>
                    <Icon size={18} />
                  </span>
                  <span className="notif-body">
                    <span className="notif-title">{notif.title}</span>
                    <span className="notif-message">{notif.message}</span>
                    {notif.createdAt && (
                      <span className="notif-time">
                        <Clock size={11} />
                        {new Date(notif.createdAt).toLocaleString()}
                      </span>
                    )}
                  </span>
                  {!notif.isRead && <span className="notif-dot" />}
                </button>
              )
            })}
          </div>
        )}
        {!inboxError && pageInfo && pageInfo.totalPages > 1 && <nav aria-label="Notification pages"><button type="button" className="btn-secondary" disabled={page === 0 || marking} onClick={() => setPage(current => current - 1)}>Previous</button><span> Page {page + 1} of {pageInfo.totalPages} </span><button type="button" className="btn-secondary" disabled={page + 1 >= pageInfo.totalPages || marking} onClick={() => setPage(current => current + 1)}>Next</button></nav>}
      </section>
    </div>
  )
}
