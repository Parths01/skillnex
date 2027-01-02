import { lazy, Suspense } from 'react'
import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import { AuthProvider } from './context/AuthContext'
import { useAuth } from './context/auth-context'
import { ThemeProvider } from './context/ThemeContext'
import { useTheme } from './context/theme-context'
import ProtectedRoute from './components/layout/ProtectedRoute'

const SelfLearnerLayout = lazy(() => import('./layouts/SelfLearnerLayout'))
const TeacherLayout = lazy(() => import('./layouts/TeacherLayout'))
const PlatformAdminLayout = lazy(() => import('./layouts/PlatformAdminLayout'))
const LandingPage = lazy(() => import('./pages/LandingPage'))
const LoginPage = lazy(() => import('./pages/LoginPage'))
const SignupPage = lazy(() => import('./pages/SignupPage'))
const ExamTakePage = lazy(() => import('./pages/ExamTakePage'))
const QuizTakePage = lazy(() => import('./pages/QuizTakePage'))
const ExamResultPage = lazy(() => import('./pages/ExamResultPage'))
const SelfDashboard = lazy(() => import('./pages/student-self/SelfDashboard'))
const MyLearning = lazy(() => import('./pages/student-self/MyLearning'))
const SelfProgress = lazy(() => import('./pages/student-self/SelfProgress'))
const StudentProfile = lazy(() => import('./pages/student-self/StudentProfile'))
const TeacherDashboard = lazy(() => import('./pages/teacher/TeacherDashboard'))
const TeacherClasses = lazy(() => import('./pages/teacher/TeacherClasses'))
const TeacherPlanner = lazy(() => import('./pages/teacher/TeacherPlanner'))
const TeacherMaterials = lazy(() => import('./pages/teacher/TeacherMaterials'))
const StudentMaterials = lazy(() => import('./pages/student-self/StudentMaterials'))
const TeacherAssignments = lazy(() => import('./pages/teacher/TeacherAssignments'))
const StudentAssignments = lazy(() => import('./pages/student-self/StudentAssignments'))
const ClassAnnouncements = lazy(() => import('./pages/ClassAnnouncements'))
const AdminClasses = lazy(() => import('./pages/platform-admin/AdminClasses'))
const QuestionBank = lazy(() => import('./pages/teacher/QuestionBank'))
const CreateExam = lazy(() => import('./pages/teacher/CreateExam'))
const StudentAnalytics = lazy(() => import('./pages/teacher/StudentAnalytics'))
const TeacherDoubts = lazy(() => import('./pages/teacher/TeacherDoubts'))
const PlatformDashboard = lazy(() => import('./pages/platform-admin/PlatformDashboard'))
const AllUsers = lazy(() => import('./pages/platform-admin/AllUsers'))
const AuditLogs = lazy(() => import('./pages/platform-admin/AuditLogs'))
const AIUsage = lazy(() => import('./pages/platform-admin/AIUsage'))
const SystemMonitor = lazy(() => import('./pages/platform-admin/SystemMonitor'))
const SubjectsPage = lazy(() => import('./pages/SubjectsPage'))
const CurriculumLibrary = lazy(() => import('./pages/CurriculumLibrary'))
const SubjectPage = lazy(() => import('./pages/SubjectPage'))
const ExamsPage = lazy(() => import('./pages/ExamsPage'))
const DoubtsPage = lazy(() => import('./pages/DoubtsPage'))
const AssistantPage = lazy(() => import('./pages/AssistantPage'))
const NotificationsPage = lazy(() => import('./pages/NotificationsPage'))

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

function RoleAssignments() {
  const { userRole } = useAuth()
  return userRole === 'teacher' ? <TeacherAssignments /> : <StudentAssignments />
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
          <Suspense fallback={<div className="page-loading"><div className="spinner" /><p>Loading page…</p></div>}>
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
                <Route path="/student/materials" element={restrictTo(STUDENT_ROLES, <StudentMaterials />)} />
                <Route path="/profile" element={restrictTo(STUDENT_ROLES, <StudentProfile />)} />
                <Route path="/progress"          element={restrictTo(STUDENT_ROLES, <SelfProgress />)} />

                {/* Teacher routes */}
                <Route path="/planner" element={restrictTo(['teacher'], <TeacherPlanner />)} />
                <Route path="/teacher/materials" element={restrictTo(['teacher'], <TeacherMaterials />)} />
                <Route path="/classes" element={restrictTo(['teacher'], <TeacherClasses />)} />
                <Route path="/question-bank"     element={restrictTo(['teacher'], <QuestionBank />)} />
                <Route path="/exams/create"      element={restrictTo(['teacher'], <CreateExam />)} />
                <Route path="/analytics"         element={restrictTo(['teacher'], <StudentAnalytics />)} />

                {/* Platform admin routes */}
                <Route path="/admin-classes" element={restrictTo(ADMIN_ROLES, <AdminClasses />)} />
                <Route path="/all-users"         element={restrictTo(ADMIN_ROLES, <AllUsers />)} />
                <Route path="/audit-logs"        element={restrictTo(ADMIN_ROLES, <AuditLogs />)} />
                <Route path="/system"            element={restrictTo(ADMIN_ROLES, <SystemMonitor />)} />
                <Route path="/platform-analytics" element={restrictTo(ADMIN_ROLES, <PlatformDashboard />)} />

                {/* Shared classroom routes */}
                <Route path="/assignments" element={restrictTo([...STUDENT_ROLES, 'teacher'], <RoleAssignments />)} />
                <Route path="/announcements" element={restrictTo([...STUDENT_ROLES, 'teacher'], <ClassAnnouncements />)} />

                {/* Shared routes */}
                <Route path="/curriculum" element={restrictTo(ALL_ROLES, <CurriculumLibrary />)} />
                <Route path="/curriculum/:chapterId" element={restrictTo(ALL_ROLES, <CurriculumLibrary />)} />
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
          </Suspense>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  )
}
