import { useCallback, useState } from 'react'
import { errorMessage } from '../api/client'

export interface AsyncState<T> {
  data: T | null
  loading: boolean
  error: string
  run: () => Promise<void>
}

/** Runs an async function on demand and tracks loading, result and error. */
export function useAsync<T>(fn: () => Promise<T>): AsyncState<T> {
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const run = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      setData(await fn())
    } catch (e) {
      setData(null)
      setError(errorMessage(e))
    } finally {
      setLoading(false)
    }
  }, [fn])

  return { data, loading, error, run }
}