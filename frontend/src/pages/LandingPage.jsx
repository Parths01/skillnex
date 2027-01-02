import { Link } from 'react-router-dom'
import { BookOpen, Brain, Shield, Zap, Star, ArrowRight, GraduationCap, Sun, Moon } from 'lucide-react'
import { useTheme } from '../context/theme-context'
import AiPrivacyNotice from '../components/ui/AiPrivacyNotice'

const features = [
  {
    icon: Brain,
    title: 'AI Study Assistant',
    desc: 'Ask academic questions and request study explanations when AI is configured.',
    color: '#4F46E5',
  },
  {
    icon: BookOpen,
    title: 'AI-Generated Notes',
    desc: 'Create summaries, examples, and explanations for supported topics when AI generation is enabled.',
    color: '#0EA5E9',
  },
  {
    icon: Shield,
    title: 'Monitored Assessments',
    desc: 'Take timed assessments that can record browser tab-switch and window-focus warnings when monitoring is enabled.',
    color: '#14B8A6',
  },
  {
    icon: Zap,
    title: 'Doubt Solver',
    desc: 'Submit your study questions, request AI-supported explanations when available, and receive teacher follow-ups.',
    color: '#F59E0B',
  },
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
            <span>Learning workspace for adults 18+</span>
          </div>
          <h1 className="hero-title">
            Learn smarter,
            <span className="gradient-text"> one topic at a time</span>
          </h1>
          <p className="hero-subtitle">
            Organize subjects, track progress, and practice assessments in a workspace for students and teachers.
            Study-only AI tools are available when the AI service is configured.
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

      <div className="landing-privacy"><AiPrivacyNotice /></div>

      {/* Features */}
      <section className="features-section">
        <h2 className="section-title">Everything You Need to Excel</h2>
        <p className="section-subtitle">Study tools for exploring topics, practicing assessments, and asking questions.</p>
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
        <p>Create your learning workspace and explore Skillnex’s study tools.</p>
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
        <p>© 2026 Skillnex · Learning workspace</p>
      </footer>
    </div>
  )
}
