import { BrowserRouter, Routes, Route, Outlet } from 'react-router-dom'
import { useState } from 'react'
import { Toaster } from 'react-hot-toast'
import { AuthProvider } from './context/AuthContext'
import ProtectedRoute from './components/layout/ProtectedRoute'
import Navbar from './components/layout/Navbar'
import Sidebar from './components/layout/Sidebar'

import LandingPage   from './pages/LandingPage'
import LoginPage     from './pages/LoginPage'
import SignupPage    from './pages/SignupPage'
import DashboardPage from './pages/DashboardPage'
import AssistantPage from './pages/AssistantPage'
import DoubtsPage    from './pages/DoubtsPage'
import SubjectsPage  from './pages/SubjectsPage'
import SubjectPage   from './pages/SubjectPage'
import './index.css'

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

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Toaster
          position="top-right"
          toastOptions={{
            style: { background: '#1e1b4b', color: '#e2e8f0', border: '1px solid #4f46e5' }
          }}
        />
        <Routes>
          {/* Public */}
          <Route path="/"       element={<LandingPage />} />
          <Route path="/login"  element={<LoginPage />} />
          <Route path="/signup" element={<SignupPage />} />

          {/* Protected – wrapped in app layout */}
          <Route element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
            <Route path="/dashboard"       element={<DashboardPage />} />
            <Route path="/assistant"       element={<AssistantPage />} />
            <Route path="/doubts"          element={<DoubtsPage />} />
            <Route path="/subjects"        element={<SubjectsPage />} />
            <Route path="/subjects/:id"    element={<SubjectPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
