import StatusBadge from './StatusBadge'
import StatusStepper from './StatusStepper'
import { formatMoney } from './status'

export default function OrderCard({ order, onCancel }) {
  return (
    <article className="order-card">
      <div className="order-card-top">
        <div><span className="eyebrow">COMMANDE #{order.id}</span><h3>{order.restaurantName}</h3></div>
        <StatusBadge status={order.status} />
      </div>
      <p className="order-items">{order.items.map((item) => `${item.quantity} × ${item.dishNameSnapshot}`).join(' · ')}</p>
      <StatusStepper status={order.status} />
      <div className="order-card-bottom">
        <strong>{formatMoney(order.totalAmount)}</strong>
        {order.status === 'PENDING' && <button type="button" className="text-button danger-text" onClick={onCancel}>Annuler la commande</button>}
      </div>
    </article>
  )
}
