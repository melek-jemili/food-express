export default function Skeleton({ rows = 3, cards = false }) {
  return (
    <div className={cards ? 'skeleton-grid' : 'skeleton-list'} aria-label="Chargement en cours" role="status">
      {Array.from({ length: rows }, (_, index) => <div className="skeleton" key={index} />)}
    </div>
  )
}
