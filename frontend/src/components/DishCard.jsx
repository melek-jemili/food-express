import FoodVisual from './FoodVisual'
import { formatMoney } from './status'

export default function DishCard({ dish, count = 0, onChange }) {
  return (
    <article className={`dish-card ${!dish.available ? 'dish-unavailable' : ''}`}>
      <FoodVisual name={dish.name} category={dish.categoryName} className="dish-art" />
      <div className="dish-info">
        <div className="dish-heading"><h3>{dish.name}</h3><strong>{formatMoney(dish.price)}</strong></div>
        <p>{dish.description || 'Préparé avec soin, à savourer sans attendre.'}</p>
        {dish.available ? (
          <div className={`quantity-control ${count ? 'has-quantity' : ''}`}>
            {count > 0 && <button type="button" aria-label={`Retirer un ${dish.name}`} onClick={() => onChange(-1)}>−</button>}
            {count > 0 && <span aria-live="polite">{count}</span>}
            <button type="button" aria-label={`Ajouter un ${dish.name}`} onClick={() => onChange(1)}>+</button>
          </div>
        ) : <span className="unavailable-label">Indisponible</span>}
      </div>
    </article>
  )
}
