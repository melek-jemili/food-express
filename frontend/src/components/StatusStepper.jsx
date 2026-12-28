const STEPS = [
  ['PENDING', 'Reçue'], ['ACCEPTED', 'Acceptée'], ['PREPARING', 'Préparation'],
  ['READY', 'Prête'], ['DELIVERY_ASSIGNED', 'En route'], ['DELIVERED', 'Livrée'],
]

export default function StatusStepper({ status }) {
  if (status === 'REJECTED' || status === 'CANCELLED') {
    return <div className="order-terminal"><span className="terminal-dot">!</span><span>{status === 'REJECTED' ? 'Commande refusée' : 'Commande annulée'}</span></div>
  }
  const currentIndex = STEPS.findIndex(([key]) => key === status)
  return (
    <ol className="status-stepper" aria-label={`Progression de la commande : ${status}`}>
      {STEPS.map(([key, label], index) => (
        <li key={key} className={`${index < currentIndex ? 'step-done' : ''} ${index === currentIndex ? 'step-current' : ''}`}>
          <span className="step-dot" aria-hidden="true">{index < currentIndex ? '✓' : ''}</span>
          <span>{label}</span>
        </li>
      ))}
    </ol>
  )
}
