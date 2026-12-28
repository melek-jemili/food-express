export default function ErrorNotice({ message, onRetry }) {
  if (!message) return null
  return (
    <div className="error-notice" role="alert">
      <span>{message}</span>
      {onRetry && <button type="button" className="text-button" onClick={onRetry}>Réessayer</button>}
    </div>
  )
}
