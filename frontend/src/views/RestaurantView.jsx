import { useState } from 'react'
import { api } from '../api'
import useApi from '../useApi'
import EmptyState from '../components/EmptyState'
import ErrorNotice from '../components/ErrorNotice'
import Modal from '../components/Modal'
import Skeleton from '../components/Skeleton'
import StatusBadge from '../components/StatusBadge'
import { formatMoney, statusMeta } from '../components/status'

const NEXT = { PENDING: ['ACCEPTED', 'REJECTED'], ACCEPTED: ['PREPARING', 'READY'], PREPARING: ['READY'] }

export default function RestaurantView({ notify }) {
  const [restaurants, reloadRestaurants, restaurantsError, restaurantsLoading] = useApi('/api/restaurants/mine')
  const [selected, setSelected] = useState(null)
  const [detail, reloadDetail, detailError, detailLoading] = useApi(selected ? `/api/restaurants/${selected}` : null, 0, null)
  const [orders, reloadOrders, ordersError, ordersLoading] = useApi('/api/orders/restaurant', 5000)
  const [restaurantForm, setRestaurantForm] = useState({ name: '', description: '', address: '' })
  const [dishForm, setDishForm] = useState({ name: '', description: '', price: '' })
  const [priceDish, setPriceDish] = useState(null)
  const [deleteDish, setDeleteDish] = useState(null)
  const [newPrice, setNewPrice] = useState('')

  const perform = async (operation, success, refresh) => {
    try {
      await operation()
      notify(success)
      refresh?.()
      return true
    } catch (error) {
      notify(error.message, 'error')
      return false
    }
  }

  const createRestaurant = async (event) => {
    event.preventDefault()
    const saved = await perform(() => api('POST', '/api/restaurants', restaurantForm), 'Restaurant créé.', reloadRestaurants)
    if (saved) setRestaurantForm({ name: '', description: '', address: '' })
  }

  const createDish = async (event) => {
    event.preventDefault()
    const saved = await perform(() => api('POST', `/api/restaurants/${selected}/dishes`, { ...dishForm, price: Number(dishForm.price) }), 'Plat ajouté.', reloadDetail)
    if (saved) setDishForm({ name: '', description: '', price: '' })
  }

  const updatePrice = async (event) => {
    event.preventDefault()
    if (!priceDish || !newPrice || Number(newPrice) < 0) return
    const saved = await perform(
      () => api('PUT', `/api/dishes/${priceDish.id}`, { name: priceDish.name, description: priceDish.description, price: Number(newPrice), categoryId: priceDish.categoryId }),
      'Prix mis à jour.',
      reloadDetail,
    )
    if (saved) setPriceDish(null)
  }

  const activeOrders = orders.filter((order) => ['PENDING', 'ACCEPTED', 'PREPARING'].includes(order.status))
  const pendingCount = orders.filter((order) => order.status === 'PENDING').length
  const preparingCount = orders.filter((order) => order.status === 'PREPARING').length

  return (
    <div className="view-stack">
      <section className="page-intro"><span className="eyebrow">ESPACE PARTENAIRE</span><h1>Votre cuisine, <em>à l'honneur.</em></h1><p>Pilotez votre activité et régalez vos clients.</p></section>
      <div className="stats-grid">
        <div className="stat-card"><span>Commandes en attente</span><strong>{pendingCount}</strong><i>🕐</i></div>
        <div className="stat-card"><span>En préparation</span><strong>{preparingCount}</strong><i>👨‍🍳</i></div>
        <div className="stat-card"><span>Restaurants</span><strong>{restaurants.length}</strong><i>🏠</i></div>
        <div className="stat-card"><span>À traiter</span><strong>{activeOrders.length}</strong><i>📦</i></div>
      </div>

      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">VOTRE ACTIVITÉ</span><h2>Mes restaurants</h2></div></div>
        <ErrorNotice message={restaurantsError} onRetry={reloadRestaurants} />
        {restaurantsLoading ? <Skeleton rows={2} /> : restaurants.length ? (
          <div className="manage-list">
            {restaurants.map((restaurant) => <article className="manage-card" key={restaurant.id}>
              <div className="manage-card-main"><span className="manage-icon">🍴</span><div><h3>{restaurant.name}</h3><p>{restaurant.address}</p></div><StatusBadge status={restaurant.active ? 'ACTIVE' : 'DESACTIVE'} /></div>
              <button type="button" className="secondary-button" onClick={() => setSelected(restaurant.id)}>Gérer le menu <span>→</span></button>
            </article>)}
          </div>
        ) : <EmptyState icon="🏡" title="Votre première adresse">Ajoutez votre restaurant pour commencer à recevoir des commandes.</EmptyState>}
        <form className="form-panel" onSubmit={createRestaurant}>
          <div><h3>Ajouter un restaurant</h3><p>Présentez votre adresse aux gourmands du quartier.</p></div>
          <div className="form-grid">
            <label>Nom du restaurant<input required placeholder="Ex. La Petite Trattoria" value={restaurantForm.name} onChange={(event) => setRestaurantForm({ ...restaurantForm, name: event.target.value })} /></label>
            <label>Adresse<input required placeholder="Adresse complète" value={restaurantForm.address} onChange={(event) => setRestaurantForm({ ...restaurantForm, address: event.target.value })} /></label>
            <label className="form-wide">Description<input placeholder="Quelques mots sur votre cuisine" value={restaurantForm.description} onChange={(event) => setRestaurantForm({ ...restaurantForm, description: event.target.value })} /></label>
          </div>
          <button type="submit" className="primary-button">Créer le restaurant <span>→</span></button>
        </form>
      </section>

      {selected && <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">CARTE & DISPONIBILITÉ</span><h2>Menu{detail?.restaurant?.name ? ` — ${detail.restaurant.name}` : ''}</h2></div><button type="button" className="text-button" onClick={() => setSelected(null)}>Fermer le menu ×</button></div>
        <ErrorNotice message={detailError} onRetry={reloadDetail} />
        {detailLoading ? <Skeleton rows={3} /> : detail?.dishes?.length ? (
          <div className="manage-list">
            {detail.dishes.map((dish) => <article className="menu-manage-card" key={dish.id}>
              <div className="menu-manage-info"><span className="dish-mini-icon">🍲</span><div><h3>{dish.name}</h3><p>{dish.description || 'Aucune description'}</p><strong>{formatMoney(dish.price)}</strong></div></div>
              <div className="menu-manage-actions">
                <label className="switch-label"><span>{dish.available ? 'Disponible' : 'Indisponible'}</span><input type="checkbox" role="switch" checked={dish.available} aria-label={`${dish.available ? 'Désactiver' : 'Activer'} ${dish.name}`} onChange={() => perform(() => api('PATCH', `/api/dishes/${dish.id}/availability`, { available: !dish.available }), dish.available ? 'Plat désactivé.' : 'Plat activé.', reloadDetail)} /><span className="switch" /></label>
                <button type="button" className="secondary-button compact-button" onClick={() => { setPriceDish(dish); setNewPrice(String(dish.price)) }}>Modifier le prix</button>
                <button type="button" className="text-button danger-text" onClick={() => setDeleteDish(dish)}>Supprimer</button>
              </div>
            </article>)}
          </div>
        ) : <EmptyState icon="📋" title="Votre menu est vide">Ajoutez votre premier plat ci-dessous.</EmptyState>}
        <form className="form-panel" onSubmit={createDish}>
          <div><h3>Ajouter un plat</h3><p>Un nouveau favori est peut-être en train de naître.</p></div>
          <div className="form-grid">
            <label>Nom du plat<input required placeholder="Ex. Lasagnes maison" value={dishForm.name} onChange={(event) => setDishForm({ ...dishForm, name: event.target.value })} /></label>
            <label>Prix (DT)<input required type="number" min="0" step="0.01" placeholder="12,50" value={dishForm.price} onChange={(event) => setDishForm({ ...dishForm, price: event.target.value })} /></label>
            <label className="form-wide">Description<input placeholder="Ingrédients, accompagnement..." value={dishForm.description} onChange={(event) => setDishForm({ ...dishForm, description: event.target.value })} /></label>
          </div>
          <button type="submit" className="primary-button">Ajouter au menu <span>+</span></button>
        </form>
      </section>}

      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">EN DIRECT</span><h2>Commandes reçues</h2></div><span className="result-count">{orders.length} commande{orders.length === 1 ? '' : 's'}</span></div>
        <ErrorNotice message={ordersError} onRetry={reloadOrders} />
        {ordersLoading ? <Skeleton rows={2} /> : orders.length ? (
          <div className="manage-list">
            {orders.map((order) => <article className="restaurant-order-card" key={order.id}>
              <div className="order-card-top"><div><span className="eyebrow">COMMANDE #{order.id}</span><h3>{formatMoney(order.totalAmount)}</h3></div><StatusBadge status={order.status} /></div>
              <p className="order-items">{order.items.map((item) => `${item.quantity} × ${item.dishNameSnapshot}`).join(' · ')}</p>
              <div className="action-row">{(NEXT[order.status] || []).map((status) => {
                const [label, tone] = statusMeta(status)
                return <button type="button" key={status} className={`action-button action-${tone}`} onClick={() => perform(() => api('PATCH', `/api/orders/${order.id}/status`, { status }), `Commande ${label.toLocaleLowerCase('fr')}.`, reloadOrders)}>{status === 'REJECTED' ? 'Refuser' : status === 'ACCEPTED' ? 'Accepter' : status === 'PREPARING' ? 'Commencer la préparation' : 'Marquer prête'}</button>
              })}</div>
            </article>)}
          </div>
        ) : <EmptyState icon="🔔" title="Tout est calme">Les nouvelles commandes apparaîtront ici.</EmptyState>}
      </section>

      {priceDish && <Modal title="Modifier le prix" onClose={() => setPriceDish(null)}>
        <form className="modal-form" onSubmit={updatePrice}>
          <p className="modal-description">Ajustez le prix de <strong>{priceDish.name}</strong>.</p>
          <label>Prix en DT<input autoFocus type="number" min="0" step="0.01" required value={newPrice} onChange={(event) => setNewPrice(event.target.value)} /></label>
          <div className="modal-actions"><button type="button" className="secondary-button" onClick={() => setPriceDish(null)}>Annuler</button><button type="submit" className="primary-button">Enregistrer</button></div>
        </form>
      </Modal>}
      {deleteDish && <Modal title="Supprimer ce plat ?" onClose={() => setDeleteDish(null)}>
        <div className="modal-form"><p className="modal-description"><strong>{deleteDish.name}</strong> sera retiré de votre menu.</p><div className="modal-actions"><button type="button" className="secondary-button" onClick={() => setDeleteDish(null)}>Garder le plat</button><button type="button" className="danger-button" onClick={async () => { const deleted = await perform(() => api('DELETE', `/api/dishes/${deleteDish.id}`), 'Plat supprimé.', reloadDetail); if (deleted) setDeleteDish(null) }}>Supprimer</button></div></div>
      </Modal>}
    </div>
  )
}
