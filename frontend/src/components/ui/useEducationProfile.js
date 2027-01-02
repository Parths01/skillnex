import { useEffect, useState } from 'react'
import api from '../../services/apiService'

export function useEducationProfile(enabled = true) {
  const [profile, setProfile] = useState(null)
  const [settled, setSettled] = useState(false)
  const [error, setError] = useState(false)
  useEffect(() => {
    let active = true
    if (enabled) {
      api.get('/api/auth/me/education')
        .then(({ data }) => { if (active) { setProfile(data); setError(false) } })
        .catch(() => { if (active) setError(true) })
        .finally(() => { if (active) setSettled(true) })
    }
    return () => { active = false }
  }, [enabled])
  return { profile: enabled ? profile : null, loading: enabled && !settled, error: enabled && error }
}

export function educationLabel(profile) {
  if (!profile?.educationLevel) return ''
  if (profile.educationLevel === 'SCHOOL' || profile.educationLevel === 'JUNIOR_COLLEGE') return profile.grade ? `Grade ${profile.grade}` : ''
  const level = { UNDERGRADUATE: 'Undergraduate', POSTGRADUATE: 'Postgraduate', OTHER: 'Other course' }[profile.educationLevel] || ''
  return [level, profile.courseName, profile.studyYear ? `Year ${profile.studyYear}` : ''].filter(Boolean).join(' · ')
}
