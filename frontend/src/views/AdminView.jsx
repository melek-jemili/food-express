import { api } from '../api'
import useApi from '../useApi'
import EmptyState from '../components/EmptyState'
import ErrorNotice from '../components/ErrorNotice'
import Skeleton from '../components/Skeleton'
import StatusBadge from '../components/StatusBadge'
import { formatMoney } from '../components/status'

export default function AdminView({ notify }) {
  const [users, , usersError, usersLoading] = useApi('/api/users')
  const [restaurants, reloadRestaurants, restaurantsError, restaurantsLoading] = useApi('/api/restaurants/all')
  const [orders, , ordersError, ordersLoading] = useApi('/api/orders', 5000)
  const [deliveries, , deliveriesError, deliveriesLoading] = useApi('/api/deliveries', 5000)
  const busy = usersLoading || restaurantsLoading || ordersLoading || deliveriesLoading
  const stats = [
    ['Utilisateurs', users.length, '👥', 'stat-peach'],
    ['Restaurants', restaurants.length, '🍴', 'stat-lilac'],
    ['Commandes', orders.length, '🧾', 'stat-yellow'],
    ['Livraisons', deliveries.length, '🛵', 'stat-green'],
  ]

  const toggleRestaurant = async (restaurant) => {
    try {
      await api('PATCH', `/api/restaurants/${restaurant.id}/active`, { active: !restaurant.active })
      notify(restaurant.active ? 'Restaurant désactivé.' : 'Restaurant activé.')
      reloadRestaurants()
    } catch (error) {
      notify(error.message, 'error')
    }
  }

  return (
    <div className="view-stack">
      <section className="page-intro"><span className="eyebrow">VUE D'ENSEMBLE</span><h1>Le tableau de bord <em>FoodExpress.</em></h1><p>Suivez la vie de la plateforme en un clin d’œil.</p></section>
      {busy ? <Skeleton rows={4} cards /> : <div className="stats-grid admin-stats">{stats.map(([label, value, icon, tone]) => <article className={`stat-card ${tone}`} key={label}><span>{label}</span><strong>{value}</strong><i aria-hidden="true">{icon}</i></article>)}</div>}
      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">PARTENAIRES</span><h2>Restaurants</h2></div><span className="result-count">{restaurants.length} au total</span></div>
        <ErrorNotice message={restaurantsError} onRetry={reloadRestaurants} />
        {restaurantsLoading ? <Skeleton rows={2} /> : restaurants.length ? (
          <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Restaurant</th><th>Adresse</th><th>Statut</th><th><span className="visually-hidden">Actions</span></th></tr></thead><tbody>
            {restaurants.map((restaurant) => <tr key={restaurant.id}><td><strong>{restaurant.name}</strong></td><td>{restaurant.address}</td><td><StatusBadge status={restaurant.active ? 'ACTIVE' : 'DESACTIVE'} /></td><td><label className="switch-label admin-switch"><span>{restaurant.active ? 'Actif' : 'Inactif'}</span><input type="checkbox" role="switch" checked={restaurant.active} aria-label={`${restaurant.active ? 'Désactiver' : 'Activer'} ${restaurant.name}`} onChange={() => toggleRestaurant(restaurant)} /><span className="switch" /></label></td></tr>)}
          </tbody></table></div>
        ) : <EmptyState icon="🏬" title="Aucun restaurant">Les nouveaux restaurants partenaires s’afficheront ici.</EmptyState>}
      </section>
      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">ACTIVITÉ</span><h2>Commandes récentes</h2></div></div>
        <ErrorNotice message={ordersError} />
        {ordersLoading ? <Skeleton rows={2} /> : orders.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Commande</th><th>Restaurant</th><th>Total</th><th>Statut</th></tr></thead><tbody>{orders.map((order) => <tr key={order.id}><td><strong>#{order.id}</strong></td><td>{order.restaurantName}</td><td>{formatMoney(order.totalAmount)}</td><td><StatusBadge status={order.status} /></td></tr>)}</tbody></table></div> : <EmptyState icon="🧾" title="Aucune commande">Les commandes de la plateforme apparaîtront ici.</EmptyState>}
      </section>
      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">SUR LE TERRAIN</span><h2>Livraisons</h2></div></div>
        <ErrorNotice message={deliveriesError} />
        {deliveriesLoading ? <Skeleton rows={2} /> : deliveries.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Livraison</th><th>Commande liée</th><th>Statut</th></tr></thead><tbody>{deliveries.map((delivery) => <tr key={delivery.id}><td><strong>#{delivery.id}</strong></td><td>Commande #{delivery.orderId}</td><td><StatusBadge status={delivery.status} /></td></tr>)}</tbody></table></div> : <EmptyState icon="🛵" title="Aucune livraison">Les livraisons en cours apparaîtront ici.</EmptyState>}
      </section>
      {usersError && <ErrorNotice message={usersError} />}
    </div>
  )
}
