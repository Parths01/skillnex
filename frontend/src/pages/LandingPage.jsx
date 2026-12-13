import { Link } from 'react-router-dom'
import { BookOpen, Brain, Shield, Zap, Star, ArrowRight, GraduationCap, Sun, Moon } from 'lucide-react'
import { useTheme } from '../context/theme-context'

const features = [
  {
    icon: Brain,
    title: 'AI Study Assistant',
    desc: 'Chat with Skillnex AI — your personal tutor available 24/7 to explain concepts and answer doubts step by step.',
    color: '#4F46E5',
  },
  {
    icon: BookOpen,
    title: 'AI-Generated Notes',
    desc: 'Generate summaries, key points, examples, or full explanations for any topic in seconds using Claude AI.',
    color: '#0EA5E9',
  },
  {
    icon: Shield,
    title: 'AI Proctored Exams',
    desc: 'Take fair exams monitored by face detection and tab-switch tracking, ensuring academic integrity.',
    color: '#14B8A6',
  },
  {
    icon: Zap,
    title: 'Instant Doubt Solving',
    desc: 'Submit any question — AI provides clear, step-by-step answers, and teachers can add detailed follow-ups.',
    color: '#F59E0B',
  },
]

const stats = [
  { value: '10K+', label: 'Students Learning' },
  { value: '500+', label: 'AI Sessions/Day' },
  { value: '50+', label: 'Classes Supported' },
  { value: '98%', label: 'Satisfaction Rate' },
]

export default function LandingPage() {
  const { theme, toggleTheme } = useTheme()

  return (
    <div className="landing">
      {/* Top Navigation */}
      <nav className="landing-nav">
        <div className="landing-brand">
          <BookOpen size={24} />
          <span>Skillnex</span>
        </div>
        <div className="landing-nav-actions">
          <button
            className="theme-toggle"
            onClick={toggleTheme}
            aria-label="Toggle theme"
            title={theme === 'dark' ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
          >
            {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <Link to="/login" className="btn-ghost">Sign In</Link>
          <Link to="/signup" className="btn-primary">Get Started</Link>
        </div>
      </nav>

      {/* Hero Header */}
      <header className="landing-header">
        <div className="hero-content">
          <div className="hero-badge">
            <Star size={14} />
            <span>AI-Powered Learning Platform</span>
          </div>
          <h1 className="hero-title">
            Learn Smarter with
            <span className="gradient-text"> AI by Your Side</span>
          </h1>
          <p className="hero-subtitle">
            Skillnex combines intelligent note generation, personalized study assistance,
            and AI-proctored exams — all in one clean learning platform for students and teachers.
          </p>
          <div className="hero-cta">
            <Link to="/signup" className="btn-primary btn-lg">
              Start Learning Free <ArrowRight size={18} />
            </Link>
            <Link to="/login" className="btn-outline btn-lg">
              <GraduationCap size={18} /> I'm a Teacher
            </Link>
          </div>
        </div>
      </header>

      {/* Stats */}
      <section className="stats-section">
        {stats.map(({ value, label }) => (
          <div key={label} className="stat-card">
            <div className="stat-value">{value}</div>
            <div className="stat-label">{label}</div>
          </div>
        ))}
      </section>

      {/* Features */}
      <section className="features-section">
        <h2 className="section-title">Everything You Need to Excel</h2>
        <p className="section-subtitle">AI-powered tools designed to make learning efficient, engaging, and personalized.</p>
        <div className="features-grid">
          {features.map(feature => {
            const FeatureIcon = feature.icon
            return (
            <div key={feature.title} className="feature-card">
              <div className="feature-icon" style={{ backgroundColor: 'var(--bg-section)', color: feature.color }}>
                <FeatureIcon size={26} />
              </div>
              <h3>{feature.title}</h3>
              <p>{feature.desc}</p>
            </div>
            )
          })}
        </div>
      </section>

      {/* CTA Banner */}
      <section className="cta-section">
        <h2>Ready to Transform Your Learning?</h2>
        <p>Join thousands of students already learning smarter with Skillnex AI.</p>
        <Link to="/signup" className="btn-primary btn-lg">
          Create Free Account <ArrowRight size={18} />
        </Link>
      </section>

      {/* Footer */}
      <footer className="landing-footer">
        <div className="footer-brand">
          <BookOpen size={20} />
          <span>Skillnex</span>
        </div>
        <p>© 2026 Skillnex · AI Learning Platform</p>
      </footer>
    </div>
  )
}
