export default function EmptyState({ icon = '🍽️', title, children }) {
  return (
    <div className="empty-state">
      <span className="empty-illustration" aria-hidden="true">{icon}</span>
      <h3>{title}</h3>
      {children && <p>{children}</p>}
    </div>
  )
}
