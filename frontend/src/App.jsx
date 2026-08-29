import { BrowserRouter, Routes, Route, Outlet } from 'react-router-dom'
import { useState } from 'react'
import { Toaster } from 'react-hot-toast'
import { AuthProvider } from './context/AuthContext'
import { ThemeProvider, useTheme } from './context/ThemeContext'
import ProtectedRoute from './components/layout/ProtectedRoute'
import Navbar from './components/layout/Navbar'
import Sidebar from './components/layout/Sidebar'

import LandingPage       from './pages/LandingPage'
import LoginPage         from './pages/LoginPage'
import SignupPage        from './pages/SignupPage'
import DashboardPage     from './pages/DashboardPage'
import AssistantPage     from './pages/AssistantPage'
import DoubtsPage        from './pages/DoubtsPage'
import SubjectsPage      from './pages/SubjectsPage'
import SubjectPage       from './pages/SubjectPage'
import ExamsPage         from './pages/ExamsPage'
import ExamTakePage      from './pages/ExamTakePage'
import ExamResultPage    from './pages/ExamResultPage'
import QuizTakePage      from './pages/QuizTakePage'
import NotificationsPage from './pages/NotificationsPage'
import SchoolAdminPage   from './pages/SchoolAdminPage'

import './index.css'

/* ── Themed toast wrapper — reads theme INSIDE ThemeProvider ── */
function ThemedToaster() {
  const { theme } = useTheme()
  return (
    <Toaster
      position="top-right"
      toastOptions={{
        style: theme === 'light'
          ? {
              background: '#FFFFFF',
              color: '#0F172A',
              border: '1px solid #E2E8F0',
              boxShadow: '0 4px 6px -1px rgba(15, 23, 42, 0.08)',
              fontSize: '14px',
              fontWeight: 500,
            }
          : {
              background: '#172033',
              color: '#E5E7EB',
              border: '1px solid #263247',
              boxShadow: '0 4px 6px -1px rgba(0, 0, 0, 0.4)',
              fontSize: '14px',
              fontWeight: 500,
            },
      }}
    />
  )
}

/* ── App shell layout (navbar + sidebar + outlet) ── */
function AppLayout() {
  const [menuOpen, setMenuOpen] = useState(false)
  return (
    <div className="app-shell">
      <Navbar onMenuToggle={() => setMenuOpen(o => !o)} menuOpen={menuOpen} />
      <div className="app-body">
        <Sidebar open={menuOpen} />
        <main className={`app-main ${menuOpen ? 'sidebar-pushed' : ''}`}>
          <Outlet />
        </main>
      </div>
    </div>
  )
}

/* ── Root ── */
export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <BrowserRouter>
          <ThemedToaster />
          <Routes>
            {/* Public */}
            <Route path="/"       element={<LandingPage />} />
            <Route path="/login"  element={<LoginPage />} />
            <Route path="/signup" element={<SignupPage />} />

            {/* Full-screen exam/quiz – no sidebar */}
            <Route element={<ProtectedRoute />}>
              <Route path="/exams/:examId/take"    element={<ExamTakePage />} />
              <Route path="/quizzes/:quizId/take"  element={<QuizTakePage />} />
            </Route>

            {/* Protected — inside app layout */}
            <Route element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
              <Route path="/dashboard"                    element={<DashboardPage />} />
              <Route path="/assistant"                    element={<AssistantPage />} />
              <Route path="/doubts"                       element={<DoubtsPage />} />
              <Route path="/subjects"                     element={<SubjectsPage />} />
              <Route path="/subjects/:id"                 element={<SubjectPage />} />
              <Route path="/exams"                        element={<ExamsPage />} />
              <Route path="/exams/result/:attemptId"      element={<ExamResultPage />} />
              <Route path="/notifications"                element={<NotificationsPage />} />
              <Route path="/school-admin"                 element={<SchoolAdminPage />} />
            </Route>
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  )
}
