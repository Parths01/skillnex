import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/auth-context'
import toast from 'react-hot-toast'
import PasswordInput from '../components/ui/PasswordInput'
import { BookOpen, UserPlus } from 'lucide-react'

export default function SignupPage() {
  const { signUp } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '', fullName: '', ageConfirmed: false })
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (form.password.length < 8) {
      toast.error('Password must be at least 8 characters')
      return
    }
    if (form.password.length > 72) {
      toast.error('Password must be 72 characters or fewer')
      return
    }
    if (!form.ageConfirmed) {
      toast.error('Please confirm you are at least 18 years old.')
      return
    }
    setLoading(true)
    const { error } = await signUp(form.email, form.password, form.fullName, 'student', form.ageConfirmed)
    setLoading(false)
    if (error) {
      toast.error(error.message)
    } else {
      toast.success('Welcome to Skillnex!')
      navigate('/dashboard')
    }
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-brand">
          <BookOpen size={32} />
          <span>Skillnex</span>
        </div>
        <h1>Create Account</h1>
        <p className="auth-subtitle">Skillnex is for adult learners aged 18 and over.</p>

        <form onSubmit={handleSubmit} className="auth-form">
          <div className="form-group">
            <label htmlFor="signup-full-name">Full Name</label>
            <input
              id="signup-full-name"
              type="text"
              placeholder="Your full name"
              value={form.fullName}
              onChange={e => setForm(f => ({ ...f, fullName: e.target.value }))}
              required
            />
          </div>
          <div className="form-group">
            <label htmlFor="signup-email">Email</label>
            <input
              id="signup-email"
              type="email"
              placeholder="you@email.com"
              value={form.email}
              onChange={e => setForm(f => ({ ...f, email: e.target.value }))}
              required
            />
          </div>
          <div className="form-group">
            <label htmlFor="signup-password">Password</label>
            <PasswordInput
              id="signup-password"
              autoComplete="new-password"
              placeholder="Minimum 8 characters"
              value={form.password}
              onChange={e => setForm(f => ({ ...f, password: e.target.value }))}
              required
            />
          </div>
          <label className="adult-confirmation">
            <input type="checkbox" required checked={form.ageConfirmed} onChange={e => setForm(f => ({ ...f, ageConfirmed: e.target.checked }))} />
            <span>I confirm that I am 18 years of age or older.</span>
          </label>
          <button type="submit" className="btn-primary btn-block" disabled={loading}>
            {loading ? 'Creating account…' : <><UserPlus size={18} /> Create Account</>}
          </button>
        </form>

        <p className="auth-switch">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </div>

      <div className="auth-backdrop" />
    </div>
  )
}
