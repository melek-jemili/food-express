import { useEffect, useMemo, useState } from 'react'
import { api } from '../api'
import useApi from '../useApi'
import Cart from '../components/Cart'
import DishCard from '../components/DishCard'
import EmptyState from '../components/EmptyState'
import ErrorNotice from '../components/ErrorNotice'
import OrderCard from '../components/OrderCard'
import RestaurantCard from '../components/RestaurantCard'
import Skeleton from '../components/Skeleton'
import { formatMoney } from '../components/status'

export default function ClientView({ notify }) {
  const [query, setQuery] = useState('')
  const [restaurants, , restaurantsError, restaurantsLoading] = useApi(`/api/restaurants?q=${encodeURIComponent(query)}`)
  const [selectedRestaurant, setSelectedRestaurant] = useState(null)
  const [detail, reloadDetail, detailError, detailLoading] = useApi(selectedRestaurant ? `/api/restaurants/${selectedRestaurant}` : null, 0, null)
  const [orders, reloadOrders, ordersError, ordersLoading] = useApi('/api/orders/my-orders', 5000)
  const [addresses] = useApi('/api/users/me/addresses')
  const [cart, setCart] = useState({})
  const [address, setAddress] = useState('')
  const [cartOpen, setCartOpen] = useState(false)
  const [category, setCategory] = useState('all')

  useEffect(() => {
    if (!address && addresses.length) {
      const defaultAddress = addresses.find((item) => item.defaultAddress) || addresses[0]
      setAddress(`${defaultAddress.street}, ${defaultAddress.postalCode} ${defaultAddress.city}`)
    }
  }, [addresses, address])

  const changeQuantity = (id, difference) => setCart((current) => {
    const quantity = Math.max(0, (current[id] || 0) + difference)
    const next = { ...current }
    if (quantity === 0) delete next[id]
    else next[id] = quantity
    return next
  })

  const dishes = detail?.dishes || []
  const categories = detail?.restaurant?.categories || detail?.categories || []
  const filteredDishes = useMemo(() => category === 'all' ? dishes : dishes.filter((dish) => String(dish.categoryId) === String(category)), [category, dishes])
  const total = dishes.reduce((sum, dish) => sum + (cart[dish.id] || 0) * Number(dish.price), 0)
  const itemCount = Object.values(cart).reduce((sum, quantity) => sum + quantity, 0)

  const selectRestaurant = (id) => {
    setSelectedRestaurant(id)
    setCart({})
    setCategory('all')
  }

  const submitOrder = async () => {
    try {
      await api('POST', '/api/orders', {
        restaurantId: selectedRestaurant,
        deliveryAddress: address,
        items: Object.entries(cart).map(([dishId, quantity]) => ({ dishId: Number(dishId), quantity })),
      })
      setCart({})
      setCartOpen(false)
      notify('Commande envoyée avec succès.')
      reloadOrders()
    } catch (error) {
      notify(error.message, 'error')
    }
  }

  const cancelOrder = async (id) => {
    try {
      await api('POST', `/api/orders/${id}/cancel`)
      notify('Commande annulée.')
      reloadOrders()
    } catch (error) {
      notify(error.message, 'error')
    }
  }

  return (
    <div className="view-stack">
      <section className="client-hero">
        <div className="hero-copy">
          <span className="eyebrow">BONJOUR, QU'EST-CE QUI VOUS FAIT ENVIE ?</span>
          <h1>Vos envies,<br /><em>livrées chez vous.</em></h1>
          <p>Les meilleures adresses du quartier, en quelques clics.</p>
        </div>
        <div className="hero-illustration" aria-hidden="true"><span>🥡</span><i>✦</i><b>🍜</b></div>
        <div className="search-wrap">
          <span aria-hidden="true">⌕</span>
          <label className="visually-hidden" htmlFor="restaurant-search">Rechercher un restaurant ou un plat</label>
          <input id="restaurant-search" type="search" placeholder="Restaurant, cuisine, plat..." value={query} onChange={(event) => setQuery(event.target.value)} />
          {query && <button type="button" className="search-clear" aria-label="Effacer la recherche" onClick={() => setQuery('')}>×</button>}
        </div>
      </section>

      <section className="content-section">
        <div className="section-heading">
          <div><span className="eyebrow">À DÉCOUVRIR</span><h2>Nos restaurants</h2></div>
          <span className="result-count">{restaurants.length} adresse{restaurants.length === 1 ? '' : 's'}</span>
        </div>
        <ErrorNotice message={restaurantsError} />
        {restaurantsLoading ? <Skeleton rows={3} cards /> : restaurants.length ? (
          <div className="restaurant-grid">
            {restaurants.map((restaurant) => <RestaurantCard key={restaurant.id} restaurant={restaurant} onSelect={() => selectRestaurant(restaurant.id)} />)}
          </div>
        ) : <EmptyState icon="🔎" title="Aucun restaurant trouvé">Essayez une autre recherche, de nouvelles saveurs vous attendent.</EmptyState>}
      </section>

      {selectedRestaurant && (
        <section className="content-section menu-section">
          <div className="menu-cover">
            <button type="button" className="back-button" onClick={() => { setSelectedRestaurant(null); setCart({}) }}>← Restaurants</button>
            <div className="menu-cover-content">
              <span className="eyebrow">NOTRE SÉLECTION</span>
              <h2>{detail?.restaurant?.name || 'Menu du restaurant'}</h2>
              <p>{detail?.restaurant?.description || 'Des recettes généreuses préparées avec passion.'}</p>
              {detail?.restaurant?.address && <span className="address-line">⌖ {detail.restaurant.address}</span>}
            </div>
            <div className="menu-emoji" aria-hidden="true">🍽️</div>
          </div>
          <div className="menu-body">
            <div className="section-heading">
              <div><span className="eyebrow">FAIT AVEC AMOUR</span><h2>À la carte</h2></div>
              <span className="result-count">{dishes.length} plats</span>
            </div>
            {categories.length > 0 && <div className="category-chips" aria-label="Filtrer par catégorie">
              <button type="button" className={category === 'all' ? 'active' : ''} onClick={() => setCategory('all')}>Tout voir</button>
              {categories.map((item) => <button type="button" key={item.id} className={String(category) === String(item.id) ? 'active' : ''} onClick={() => setCategory(item.id)}>{item.name}</button>)}
            </div>}
            <ErrorNotice message={detailError} onRetry={reloadDetail} />
            {detailLoading ? <Skeleton rows={4} /> : filteredDishes.length ? (
              <div className="dish-grid">
                {filteredDishes.map((dish) => <DishCard key={dish.id} dish={dish} count={cart[dish.id] || 0} onChange={(diff) => changeQuantity(dish.id, diff)} />)}
              </div>
            ) : <EmptyState icon="🍳" title="Le menu se prépare">Aucun plat n'est disponible dans cette catégorie pour le moment.</EmptyState>}
          </div>
        </section>
      )}

      <section className="content-section orders-section">
        <div className="section-heading"><div><span className="eyebrow">ON S'OCCUPE DE TOUT</span><h2>Mes commandes</h2></div></div>
        <ErrorNotice message={ordersError} onRetry={reloadOrders} />
        {ordersLoading ? <Skeleton rows={2} /> : orders.length ? (
          <div className="order-list">{orders.map((order) => <OrderCard key={order.id} order={order} onCancel={() => cancelOrder(order.id)} />)}</div>
        ) : <EmptyState icon="🛵" title="Pas encore de commande">Choisissez une adresse et votre prochain repas est en route.</EmptyState>}
      </section>

      <Cart count={itemCount} total={total} open={cartOpen} onOpen={(open) => setCartOpen(typeof open === 'boolean' ? open : !cartOpen)}>
        <div className="cart-content">
          <p className="cart-restaurant">{detail?.restaurant?.name}</p>
          <div className="cart-items">
            {dishes.filter((dish) => cart[dish.id]).map((dish) => (
              <div className="cart-item" key={dish.id}>
                <span className="cart-quantity">{cart[dish.id]}×</span>
                <span className="cart-item-name">{dish.name}</span>
                <strong>{formatMoney(dish.price * cart[dish.id])}</strong>
                <div className="quantity-control has-quantity compact">
                  <button type="button" aria-label={`Retirer un ${dish.name}`} onClick={() => changeQuantity(dish.id, -1)}>−</button>
                  <span>{cart[dish.id]}</span>
                  <button type="button" aria-label={`Ajouter un ${dish.name}`} onClick={() => changeQuantity(dish.id, 1)}>+</button>
                </div>
              </div>
            ))}
          </div>
          <label className="field-label" htmlFor="delivery-address">Adresse de livraison</label>
          <input id="delivery-address" className="field-input" placeholder="Rue, code postal, ville" value={address} onChange={(event) => setAddress(event.target.value)} />
          <div className="cart-total"><span>Total à régler</span><strong>{formatMoney(total)}</strong></div>
          <button type="button" className="primary-button full-button" disabled={!total || !address} onClick={submitOrder}>Commander <span>→</span></button>
        </div>
      </Cart>
    </div>
  )
}
