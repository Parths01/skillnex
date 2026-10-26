import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import { AuthProvider, useAuth } from './context/AuthContext'
import { ThemeProvider, useTheme } from './context/ThemeContext'
import ProtectedRoute from './components/layout/ProtectedRoute'

// ── Layouts ──
import SelfLearnerLayout    from './layouts/SelfLearnerLayout'
import TeacherLayout        from './layouts/TeacherLayout'
import PlatformAdminLayout  from './layouts/PlatformAdminLayout'

// ── Public Pages ──
import LandingPage   from './pages/LandingPage'
import LoginPage     from './pages/LoginPage'
import SignupPage    from './pages/SignupPage'

// ── Shared (exam/quiz runner - fullscreen, no sidebar) ──
import ExamTakePage    from './pages/ExamTakePage'
import QuizTakePage    from './pages/QuizTakePage'
import ExamResultPage  from './pages/ExamResultPage'

// ── Student Self Pages ──
import SelfDashboard from './pages/student-self/SelfDashboard'
import MyLearning    from './pages/student-self/MyLearning'
import SelfProgress  from './pages/student-self/SelfProgress'

// ── Teacher Pages ──
import TeacherDashboard  from './pages/teacher/TeacherDashboard'
import QuestionBank      from './pages/teacher/QuestionBank'
import CreateExam        from './pages/teacher/CreateExam'
import StudentAnalytics  from './pages/teacher/StudentAnalytics'
import TeacherDoubts     from './pages/teacher/TeacherDoubts'

// ── Platform Admin Pages ──
import PlatformDashboard from './pages/platform-admin/PlatformDashboard'
import AllUsers          from './pages/platform-admin/AllUsers'
import AuditLogs         from './pages/platform-admin/AuditLogs'
import AIUsage           from './pages/platform-admin/AIUsage'
import SystemMonitor     from './pages/platform-admin/SystemMonitor'

// ── Shared Functional Pages ──
import SubjectsPage      from './pages/SubjectsPage'
import SubjectPage       from './pages/SubjectPage'
import ExamsPage         from './pages/ExamsPage'
import DoubtsPage        from './pages/DoubtsPage'
import AssistantPage     from './pages/AssistantPage'
import NotificationsPage from './pages/NotificationsPage'

import './index.css'

const STUDENT_ROLES = ['student']
const ADMIN_ROLES = ['admin']
const ALL_ROLES = ['student', 'teacher', 'admin']

function restrictTo(allowedRoles, page) {
  return <ProtectedRoute allowedRoles={allowedRoles}>{page}</ProtectedRoute>
}

/* ── Themed Toaster ── */
function ThemedToaster() {
  const { theme } = useTheme()
  return (
    <Toaster position="top-right" toastOptions={{
      style: theme === 'light'
        ? { background: '#fff', color: '#0F172A', border: '1px solid #E2E8F0', fontSize: '14px', fontWeight: 500 }
        : { background: '#172033', color: '#E5E7EB', border: '1px solid #263247', fontSize: '14px', fontWeight: 500 },
    }} />
  )
}

/* ── Auth Guard ── */
function AuthGuard() {
  const { user, loading } = useAuth()
  if (loading) return (
    <div className="page-loading">
      <div className="spinner" />
      <p>Authenticating…</p>
    </div>
  )
  if (!user) return <Navigate to="/login" replace />
  return <Outlet />
}

/* ── Dynamic Role Layout Dispatcher ── */
function RoleBasedLayout() {
  const { userRole } = useAuth()
  if (userRole === 'admin')         return <PlatformAdminLayout><Outlet /></PlatformAdminLayout>
  if (userRole === 'teacher')        return <TeacherLayout><Outlet /></TeacherLayout>
  if (userRole === 'student')        return <SelfLearnerLayout><Outlet /></SelfLearnerLayout>
  return <Navigate to="/login" replace />
}

/* ── Dynamic Role Dashboard Dispatcher ── */
function RoleDashboard() {
  const { userRole } = useAuth()
  if (userRole === 'admin')         return <PlatformDashboard />
  if (userRole === 'teacher')        return <TeacherDashboard />
  return <SelfDashboard />
}

/* ── Dynamic Role Doubts Dispatcher ── */
function RoleDoubts() {
  const { userRole } = useAuth()
  if (userRole === 'teacher') return <TeacherDoubts />
  return <DoubtsPage />
}

function RoleAssistant() {
  const { userRole } = useAuth()
  if (userRole === 'admin') return <AIUsage />
  return <AssistantPage />
}

/* ── Root App ── */
export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <BrowserRouter>
          <ThemedToaster />
          <Routes>
            {/* Public routes */}
            <Route path="/"       element={<LandingPage />} />
            <Route path="/login"  element={<LoginPage />} />
            <Route path="/signup" element={<SignupPage />} />

            {/* Full-screen exam/quiz (isolated without sidebar layout) */}
            <Route element={<AuthGuard />}>
              <Route path="/exams/:examId/take"   element={restrictTo(STUDENT_ROLES, <ExamTakePage />)} />
              <Route path="/quizzes/:quizId/take" element={restrictTo(STUDENT_ROLES, <QuizTakePage />)} />
            </Route>

            {/* All authenticated routes wrapped in role-based layout */}
            <Route element={<AuthGuard />}>
              <Route element={<RoleBasedLayout />}>
                <Route path="/dashboard"         element={restrictTo(ALL_ROLES, <RoleDashboard />)} />
                
                {/* Self learner routes */}
                <Route path="/my-learning"       element={restrictTo(STUDENT_ROLES, <MyLearning />)} />
                <Route path="/progress"          element={restrictTo(STUDENT_ROLES, <SelfProgress />)} />

                {/* Teacher routes */}
                <Route path="/question-bank"     element={restrictTo(['teacher'], <QuestionBank />)} />
                <Route path="/exams/create"      element={restrictTo(['teacher'], <CreateExam />)} />
                <Route path="/analytics"         element={restrictTo(['teacher'], <StudentAnalytics />)} />

                {/* Platform admin routes */}
                <Route path="/all-users"         element={restrictTo(ADMIN_ROLES, <AllUsers />)} />
                <Route path="/audit-logs"        element={restrictTo(ADMIN_ROLES, <AuditLogs />)} />
                <Route path="/system"            element={restrictTo(ADMIN_ROLES, <SystemMonitor />)} />
                <Route path="/platform-analytics" element={restrictTo(ADMIN_ROLES, <PlatformDashboard />)} />

                {/* Shared routes */}
                <Route path="/subjects"          element={restrictTo(ALL_ROLES, <SubjectsPage />)} />
                <Route path="/subjects/:id"      element={restrictTo(ALL_ROLES, <SubjectPage />)} />
                <Route path="/exams"             element={restrictTo([...STUDENT_ROLES, 'teacher'], <ExamsPage />)} />
                <Route path="/exams/result/:attemptId" element={restrictTo([...STUDENT_ROLES, 'teacher'], <ExamResultPage />)} />
                <Route path="/doubts"            element={restrictTo(ALL_ROLES, <RoleDoubts />)} />
                <Route path="/assistant"         element={restrictTo(ALL_ROLES, <RoleAssistant />)} />
                <Route path="/notifications"     element={restrictTo(ALL_ROLES, <NotificationsPage />)} />

                {/* Fallback */}
                <Route path="*"                  element={<Navigate to="/dashboard" replace />} />
              </Route>
            </Route>
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  )
}
