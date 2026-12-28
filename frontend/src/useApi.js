import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

export default function useApi(path, interval = 0, init = []) {
  const [data, setData] = useState(init)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(Boolean(path))
  const load = useCallback(() => {
    if (!path) return Promise.resolve()
    return api('GET', path)
      .then((result) => { setData(result); setError(null) })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [path])

  useEffect(() => {
    setLoading(Boolean(path))
    load()
    if (!interval) return undefined
    const timer = setInterval(load, interval)
    return () => clearInterval(timer)
  }, [load, interval, path])

  return [data, load, error, loading]
}
