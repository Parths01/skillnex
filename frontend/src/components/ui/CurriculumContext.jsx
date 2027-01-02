import { Link } from 'react-router-dom'
import { BookOpen } from 'lucide-react'
import '../../pages/curriculum.css'

export default function CurriculumContext({ curriculumId, chapter, pending, error, clearPath }) {
  if (!curriculumId) return null
  return <div className="curriculum-context" role="status">
    {pending ? <span>Loading chapter context…</span> : error ? <span>Chapter unavailable. Clear context to continue.</span> :
      <span><BookOpen size={14} style={{ verticalAlign: 'middle', marginRight: 5 }} /> {chapter.grade != null ? `Grade ${chapter.grade}` : chapter.stage === 'POSTGRADUATE' ? 'Postgraduate starter' : 'Undergraduate starter'} · <strong>{chapter.title}</strong></span>}
    <Link to={clearPath}>Clear chapter</Link>
  </div>
}
