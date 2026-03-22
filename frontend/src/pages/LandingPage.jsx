import { Link } from 'react-router-dom'
import { BookOpen, Brain, Shield, Zap, Star, ArrowRight, GraduationCap } from 'lucide-react'

const features = [
  {
    icon: Brain,
    title: 'AI Study Assistant',
    desc: 'Chat with Skillnex AI — your personal tutor available 24/7 to explain concepts and answer doubts step by step.',
    color: '#7c3aed',
  },
  {
    icon: BookOpen,
    title: 'AI-Generated Notes',
    desc: 'Generate summaries, key points, examples, or full explanations for any topic in seconds using Claude AI.',
    color: '#0ea5e9',
  },
  {
    icon: Shield,
    title: 'AI Proctored Exams',
    desc: 'Take fair exams monitored by face detection and tab-switch tracking, ensuring academic integrity.',
    color: '#10b981',
  },
  {
    icon: Zap,
    title: 'Instant Doubt Solving',
    desc: 'Submit any question — AI provides clear, step-by-step answers, and teachers can add detailed follow-ups.',
    color: '#f59e0b',
  },
]

const stats = [
  { value: '10K+', label: 'Students Learning' },
  { value: '500+', label: 'AI Sessions/Day' },
  { value: '50+', label: 'Schools Onboard' },
  { value: '98%', label: 'Satisfaction Rate' },
]

export default function LandingPage() {
  return (
    <div className="landing">
      {/* Hero */}
      <header className="landing-header">
        <nav className="landing-nav">
          <div className="landing-brand">
            <BookOpen size={26} />
            <span>Skillnex</span>
          </div>
          <div className="landing-nav-actions">
            <Link to="/login" className="btn-ghost">Sign In</Link>
            <Link to="/signup" className="btn-primary">Get Started</Link>
          </div>
        </nav>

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
            Skillnex combines Claude AI, smart note generation, personalized study assistance,
            and AI-proctored exams — all in one platform for students and schools.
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

        <div className="hero-glow" />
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
          {features.map(({ icon: Icon, title, desc, color }) => (
            <div key={title} className="feature-card">
              <div className="feature-icon" style={{ background: color + '22', color }}>
                <Icon size={28} />
              </div>
              <h3>{title}</h3>
              <p>{desc}</p>
            </div>
          ))}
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
