import { useCallback, useEffect, useState } from 'react'
import api from '../../services/apiService'

export default function useTelemetry(endpoint = 'telemetry') {
  const [result, setResult] = useState({ data: null, error: false, loading: true, latency: null })
  const [generation, setGeneration] = useState(0)
  const refresh = useCallback(() => {
    setResult({ data: null, error: false, loading: true, latency: null })
    setGeneration(value => value + 1)
  }, [])
  useEffect(() => {
    let alive = true
    const start = performance.now()
    api.get('/api/admin/' + endpoint).then(res => {
      if (alive) setResult({ data: res.data, error: false, loading: false, latency: Math.round(performance.now() - start) })
    }).catch(() => {
      if (alive) setResult({ data: null, error: true, loading: false, latency: null })
    })
    return () => { alive = false }
  }, [endpoint, generation])
  return { ...result, refresh }
}
