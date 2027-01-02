import { useEffect, useState } from 'react'
import api from '../../services/apiService'

export function useCurriculumContext(curriculumId) {
  const [chapter, setChapter] = useState(null)
  const [error, setError] = useState(false)
  useEffect(() => {
    let active = true
    if (curriculumId) {
      api.get(`/api/curriculum/${encodeURIComponent(curriculumId)}`)
        .then(({ data }) => { if (active) { setChapter(data); setError(false) } })
        .catch(() => { if (active) setError(true) })
    }
    return () => { active = false }
  }, [curriculumId])
  return { chapter, error, pending: Boolean(curriculumId) && !chapter && !error }
}
