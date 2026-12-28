import { useCallback, useEffect, useState } from 'react'
import { claims, setToken } from './auth'
import Header from './components/Header'
import Toast from './components/Toast'
import AdminView from './views/AdminView'
import ClientView from './views/ClientView'
import DeliveryView from './views/DeliveryView'
import LoginView from './views/LoginView'
import RestaurantView from './views/RestaurantView'

const TABS = [
  ['CLIENT', 'Client', ClientView],
  ['RESTAURANT', 'Restaurateur', RestaurantView],
  ['DELIVERY', 'Livreur', DeliveryView],
  ['ADMIN', 'Admin', AdminView],
]

export default function App() {
  const [user, setUser] = useState(claims())
  const [tab, setTab] = useState(null)
  const [toast, setToast] = useState(null)

  const notify = useCallback((message, type = 'success') => {
    setToast({ message, type, id: Date.now() })
  }, [])

  useEffect(() => {
    if (!toast) return undefined
    const timer = setTimeout(() => setToast(null), 4200)
    return () => clearTimeout(timer)
  }, [toast])

  if (!user) return <LoginView onLogin={() => setUser(claims())} />

  const roles = user.roles || []
  const tabs = TABS.filter(([role]) => roles.includes(role))
  const current = tabs.find(([role]) => role === tab) || tabs[0]
  const View = current?.[2]

  return (
    <>
      <Header
        email={user.email}
        tabs={tabs}
        current={current}
        onTab={setTab}
        onLogout={() => { setToken(null); setUser(null) }}
      />
      <main className="app-main">
        {View ? <View key={current[0]} notify={notify} /> : <section className="content-section"><div className="empty-role"><span aria-hidden="true">✨</span><h2>Aucun rôle applicatif attribué</h2><p>Votre compte n’a pas encore accès à un espace FoodExpress.</p></div></section>}
      </main>
      <Toast toast={toast} onClose={() => setToast(null)} />
    </>
  )
}
