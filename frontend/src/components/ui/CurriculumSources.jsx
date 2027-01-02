import { Link } from 'react-router-dom'
import { BookOpen } from 'lucide-react'
import '../../pages/curriculum.css'

export default function CurriculumSources({ sources }) {
  const chapters = Array.isArray(sources)
    ? sources.filter(source => source && source.id != null && typeof source.title === 'string' && source.title.trim())
    : []
  if (!chapters.length) return null
  const uniqueChapters = [...new Map(chapters.map(chapter => [String(chapter.id), chapter])).values()]
  return <div className="curriculum-sources">
    <strong>Study chapters:</strong>
    {uniqueChapters.map(chapter => <Link key={chapter.id} to={`/curriculum/${encodeURIComponent(chapter.id)}`}><BookOpen size={13} />{chapter.title}</Link>)}
  </div>
}
