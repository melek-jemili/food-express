export default function Toast({ toast, onClose }) {
  if (!toast) return null
  return (
    <div className={`toast toast-${toast.type || 'success'}`} role="status" aria-live="polite">
      <span>{toast.type === 'error' ? '!' : '✓'}</span>
      <p>{toast.message}</p>
      <button type="button" className="toast-close" aria-label="Fermer la notification" onClick={onClose}>×</button>
    </div>
  )
}
