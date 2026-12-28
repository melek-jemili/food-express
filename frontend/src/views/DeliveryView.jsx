import useApi from '../useApi'
import { api } from '../api'
import EmptyState from '../components/EmptyState'
import ErrorNotice from '../components/ErrorNotice'
import Skeleton from '../components/Skeleton'
import StatusBadge from '../components/StatusBadge'

const NEXT = { ASSIGNED: ['PICKED_UP', 'Marquer récupérée'], PICKED_UP: ['DELIVERED', 'Confirmer la livraison'] }

export default function DeliveryView({ notify }) {
  const [available, reloadAvailable, availableError, availableLoading] = useApi('/api/deliveries/available', 5000)
  const [mine, reloadMine, mineError, mineLoading] = useApi('/api/deliveries/mine', 5000)
  const reload = () => { reloadAvailable(); reloadMine() }

  const perform = async (operation, success) => {
    try {
      await operation()
      notify(success)
      reload()
    } catch (error) {
      notify(error.message, 'error')
    }
  }

  return (
    <div className="view-stack">
      <section className="page-intro delivery-intro"><span className="eyebrow">ESPACE LIVREUR</span><h1>Un repas chaud,<br /><em>un sourire en chemin.</em></h1><p>Vos prochaines courses et vos livraisons en un seul endroit.</p><span className="delivery-illustration" aria-hidden="true">🛵</span></section>
      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">À PROXIMITÉ</span><h2>Livraisons disponibles</h2></div><span className="result-count">{available.length} course{available.length === 1 ? '' : 's'}</span></div>
        <ErrorNotice message={availableError} onRetry={reloadAvailable} />
        {availableLoading ? <Skeleton rows={2} /> : available.length ? (
          <div className="delivery-grid">{available.map((delivery) => <article className="delivery-card" key={delivery.id}>
            <div className="delivery-card-icon" aria-hidden="true">🧾</div>
            <div className="delivery-card-main"><span className="eyebrow">COMMANDE #{delivery.orderId}</span><h3>Nouvelle livraison</h3><p className="delivery-address">⌖ {delivery.deliveryAddress}</p></div>
            <button type="button" className="primary-button mobile-full-button" onClick={() => perform(() => api('PATCH', `/api/deliveries/${delivery.id}/assign`), 'Livraison acceptée.')}>Accepter <span>→</span></button>
          </article>)}</div>
        ) : <EmptyState icon="📍" title="Aucune course à proximité">Gardez l’œil ouvert, les prochaines livraisons arriveront ici.</EmptyState>}
      </section>
      <section className="content-section">
        <div className="section-heading"><div><span className="eyebrow">VOTRE TOURNÉE</span><h2>Mes livraisons</h2></div></div>
        <ErrorNotice message={mineError} onRetry={reloadMine} />
        {mineLoading ? <Skeleton rows={2} /> : mine.length ? (
          <div className="delivery-grid">{mine.map((delivery) => {
            const next = NEXT[delivery.status]
            return <article className="delivery-card" key={delivery.id}>
              <div className="delivery-card-icon" aria-hidden="true">{delivery.status === 'PICKED_UP' ? '🛵' : '📦'}</div>
              <div className="delivery-card-main"><div className="delivery-heading"><span className="eyebrow">COMMANDE #{delivery.orderId}</span><StatusBadge status={delivery.status} /></div><h3>{delivery.status === 'PICKED_UP' ? 'En route vers le client' : 'À récupérer au restaurant'}</h3><p className="delivery-address">⌖ {delivery.deliveryAddress}</p></div>
              {next && <button type="button" className={`primary-button mobile-full-button ${delivery.status === 'PICKED_UP' ? 'delivery-done-button' : ''}`} onClick={() => perform(() => api('PATCH', `/api/deliveries/${delivery.id}/status`, { status: next[0] }), delivery.status === 'PICKED_UP' ? 'Livraison terminée. Merci !' : 'Commande récupérée au restaurant.')}>{next[1]} <span>→</span></button>}
            </article>
          })}</div>
        ) : <EmptyState icon="🗺️" title="Votre tournée est libre">Acceptez une livraison pour la voir apparaître ici.</EmptyState>}
      </section>
    </div>
  )
}
