import { useCallback, useEffect, useRef, useState } from 'react'
import api from '../../services/apiService'

const PROGRESS_URL = '/api/curriculum/progress'

export function isProgressRecord(record) {
  return typeof record?.chapterId === 'string' && typeof record.completed === 'boolean'
    && Number.isInteger(record.attempts) && record.attempts >= 0
    && Number.isInteger(record.correctAnswers) && record.correctAnswers >= 0
    && Number.isInteger(record.totalQuestions) && record.totalQuestions >= record.correctAnswers
}

export function useCurriculumProgress(enabled = true) {
  const [state, setState] = useState({ records: [], loading: true, error: false })
  const [revision, setRevision] = useState(0)
  const mutationLock = useRef(false)
  const [mutating, setMutating] = useState(false)
  const beginMutation = useCallback(() => {
    if (mutationLock.current) return false
    mutationLock.current = true
    setMutating(true)
    return true
  }, [])
  const finishMutation = useCallback(() => {
    mutationLock.current = false
    setMutating(false)
  }, [])
  const reload = useCallback(() => {
    setState(previous => ({ ...previous, loading: true, error: false }))
    setRevision(value => value + 1)
  }, [])
  useEffect(() => {
    if (!enabled) return
    let active = true
    api.get(PROGRESS_URL).then(({ data }) => {
      if (!Array.isArray(data) || !data.every(isProgressRecord)) throw new Error('Invalid progress response')
      if (active) setState({ records: data, loading: false, error: false })
    }).catch(() => {
      if (active) setState({ records: [], loading: false, error: true })
    })
    return () => { active = false }
  }, [enabled, revision])

  const update = useCallback(record => {
    if (!isProgressRecord(record)) throw new Error('Invalid progress update')
    setState(previous => ({ ...previous, records: [...previous.records.filter(item => item.chapterId !== record.chapterId), record] }))
  }, [])
  return { records: enabled ? state.records : [], loading: enabled && state.loading, error: enabled && state.error, reload, update, mutating, beginMutation, finishMutation }
}

export const saveChapterCompletion = (id, completed) =>
  api.put(`${PROGRESS_URL}/${encodeURIComponent(id)}`, { completed })
export const saveChapterPractice = (id, correctAnswers, totalQuestions) =>
  api.post(`${PROGRESS_URL}/${encodeURIComponent(id)}/practice`, { correctAnswers, totalQuestions })
