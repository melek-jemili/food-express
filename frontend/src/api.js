import { getToken, setToken } from './auth'

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080'

async function call(method, path, body, auth) {
  const headers = {}
  if (body) headers['Content-Type'] = 'application/json'
  if (auth) headers.Authorization = 'Bearer ' + getToken()
  const res = await fetch(API + path, { method, headers, body: body ? JSON.stringify(body) : undefined })
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = text }
  if (!res.ok) {
    if (auth && res.status === 401) { setToken(null); window.location.reload() }
    const e = new Error((data && data.message) || (typeof data === 'string' && data) || res.statusText)
    e.status = res.status
    throw e
  }
  return data
}

export const api = (method, path, body) => call(method, path, body, true)
export const publicPost = (path, body) => call('POST', path, body, false)
