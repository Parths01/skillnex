import { Link } from 'react-router-dom'
import { GraduationCap } from 'lucide-react'
import { educationLabel } from './useEducationProfile'
import '../../pages/curriculum.css'

export default function EducationContext({ profile, loading, error, chapterSelected = false }) {
  if (chapterSelected) return null
  const label = educationLabel(profile)
  if (loading) return <div className="curriculum-context" role="status">Loading education profile…</div>
  if (error) return <div className="curriculum-context"><span>Education profile unavailable. You can still ask general academic questions.</span><Link to="/profile">Profile</Link></div>
  return <div className="curriculum-context">
    <span><GraduationCap size={15} style={{ verticalAlign: 'middle', marginRight: 5 }} /> {label ? <>Study level: <strong>{label}</strong></> : 'Set your education level for tailored study assistance.'}</span>
    <Link to="/profile">{label ? 'Change profile' : 'Set profile'}</Link>
  </div>
}
