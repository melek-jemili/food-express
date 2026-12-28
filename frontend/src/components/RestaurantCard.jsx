import FoodVisual from './FoodVisual'

export default function RestaurantCard({ restaurant, onSelect }) {
  return (
    <article className="restaurant-card">
      <button type="button" className="card-hit-area" onClick={onSelect} aria-label={`Voir le menu de ${restaurant.name}`}>
        <FoodVisual name={restaurant.name} className="restaurant-art" />
        <div className="restaurant-info">
          <div className="restaurant-title-row"><h3>{restaurant.name}</h3><span className="rating">★ 4,8</span></div>
          <p>{restaurant.description || 'Une belle adresse à découvrir.'}</p>
          <span className="address-line">⌖ {restaurant.address}</span>
        </div>
      </button>
    </article>
  )
}
