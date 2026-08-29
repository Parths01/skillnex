import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import { AuthProvider, useAuth } from './context/AuthContext'
import { ThemeProvider, useTheme } from './context/ThemeContext'

// ── Layouts ──
import SelfLearnerLayout    from './layouts/SelfLearnerLayout'
import SchoolStudentLayout  from './layouts/SchoolStudentLayout'
import TeacherLayout        from './layouts/TeacherLayout'
import SchoolAdminLayout    from './layouts/SchoolAdminLayout'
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

// ── School Student Pages ──
import SchoolDashboard  from './pages/student-school/SchoolDashboard'
import MyClass          from './pages/student-school/MyClass'
import SchoolPerformance from './pages/student-school/SchoolPerformance'

// ── Teacher Pages ──
import TeacherDashboard  from './pages/teacher/TeacherDashboard'
import MyClasses         from './pages/teacher/MyClasses'
import QuestionBank      from './pages/teacher/QuestionBank'
import CreateExam        from './pages/teacher/CreateExam'
import StudentAnalytics  from './pages/teacher/StudentAnalytics'
import TeacherDoubts     from './pages/teacher/TeacherDoubts'

// ── School Admin Pages ──
import AdminDashboard    from './pages/school-admin/AdminDashboard'
import ManageStudents    from './pages/school-admin/ManageStudents'
import ManageTeachers    from './pages/school-admin/ManageTeachers'
import SchoolAnalytics   from './pages/school-admin/SchoolAnalytics'

// ── Platform Admin Pages ──
import PlatformDashboard from './pages/platform-admin/PlatformDashboard'
import AllSchools        from './pages/platform-admin/AllSchools'
import AllUsers          from './pages/platform-admin/AllUsers'
import AuditLogs         from './pages/platform-admin/AuditLogs'

// ── Shared Functional Pages ──
import SubjectsPage      from './pages/SubjectsPage'
import SubjectPage       from './pages/SubjectPage'
import ExamsPage         from './pages/ExamsPage'
import DoubtsPage        from './pages/DoubtsPage'
import AssistantPage     from './pages/AssistantPage'
import NotificationsPage from './pages/NotificationsPage'
import SchoolAdminPage   from './pages/SchoolAdminPage'

import './index.css'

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
  if (userRole === 'platform_admin') return <PlatformAdminLayout><Outlet /></PlatformAdminLayout>
  if (userRole === 'school_admin')   return <SchoolAdminLayout><Outlet /></SchoolAdminLayout>
  if (userRole === 'teacher')        return <TeacherLayout><Outlet /></TeacherLayout>
  if (userRole === 'student_school') return <SchoolStudentLayout><Outlet /></SchoolStudentLayout>
  return <SelfLearnerLayout><Outlet /></SelfLearnerLayout>
}

/* ── Dynamic Role Dashboard Dispatcher ── */
function RoleDashboard() {
  const { userRole } = useAuth()
  if (userRole === 'platform_admin') return <PlatformDashboard />
  if (userRole === 'school_admin')   return <AdminDashboard />
  if (userRole === 'teacher')        return <TeacherDashboard />
  if (userRole === 'student_school') return <SchoolDashboard />
  return <SelfDashboard />
}

/* ── Dynamic Role Doubts Dispatcher ── */
function RoleDoubts() {
  const { userRole } = useAuth()
  if (userRole === 'teacher') return <TeacherDoubts />
  return <DoubtsPage />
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
              <Route path="/exams/:examId/take"   element={<ExamTakePage />} />
              <Route path="/quizzes/:quizId/take" element={<QuizTakePage />} />
            </Route>

            {/* All authenticated routes wrapped in role-based layout */}
            <Route element={<AuthGuard />}>
              <Route element={<RoleBasedLayout />}>
                <Route path="/dashboard"         element={<RoleDashboard />} />
                
                {/* Self learner routes */}
                <Route path="/my-learning"       element={<MyLearning />} />
                <Route path="/progress"          element={<SelfProgress />} />

                {/* School student routes */}
                <Route path="/my-class"          element={<MyClass />} />
                <Route path="/performance"       element={<SchoolPerformance />} />

                {/* Teacher routes */}
                <Route path="/my-classes"        element={<MyClasses />} />
                <Route path="/question-bank"     element={<QuestionBank />} />
                <Route path="/exams/create"      element={<CreateExam />} />
                <Route path="/analytics"         element={<StudentAnalytics />} />

                {/* School admin routes */}
                <Route path="/school-overview"   element={<SchoolAdminPage />} />
                <Route path="/school-admin"      element={<SchoolAdminPage />} />
                <Route path="/manage-students"   element={<ManageStudents />} />
                <Route path="/manage-teachers"   element={<ManageTeachers />} />
                <Route path="/school-analytics"  element={<SchoolAnalytics />} />

                {/* Platform admin routes */}
                <Route path="/all-schools"       element={<AllSchools />} />
                <Route path="/all-users"         element={<AllUsers />} />
                <Route path="/audit-logs"        element={<AuditLogs />} />
                <Route path="/system"            element={<AuditLogs />} />
                <Route path="/platform-analytics" element={<SchoolAnalytics />} />

                {/* Shared routes */}
                <Route path="/subjects"          element={<SubjectsPage />} />
                <Route path="/subjects/:id"      element={<SubjectPage />} />
                <Route path="/exams"             element={<ExamsPage />} />
                <Route path="/exams/result/:attemptId" element={<ExamResultPage />} />
                <Route path="/doubts"            element={<RoleDoubts />} />
                <Route path="/assistant"         element={<AssistantPage />} />
                <Route path="/notifications"     element={<NotificationsPage />} />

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
