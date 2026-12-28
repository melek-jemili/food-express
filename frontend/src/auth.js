const KEY = 'fe_token'

export const getToken = () => sessionStorage.getItem(KEY)
export const setToken = (t) => (t ? sessionStorage.setItem(KEY, t) : sessionStorage.removeItem(KEY))

/** Claims du JWT courant (null si absent ou expire). La verification reelle est faite par le backend. */
export function claims() {
  const t = getToken()
  if (!t) return null
  try {
    const p = JSON.parse(atob(t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
    return p.exp * 1000 > Date.now() ? p : null
  } catch {
    return null
  }
}
