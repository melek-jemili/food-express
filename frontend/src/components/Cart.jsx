import { formatMoney } from './status'

export default function Cart({ count, total, open, onOpen, children }) {
  if (!count) return null
  return (
    <>
      <button type="button" className="cart-bar" onClick={onOpen} aria-expanded={open}>
        <span className="cart-count">{count}</span><span>Voir le panier</span><strong>{formatMoney(total)}</strong><span aria-hidden="true">↑</span>
      </button>
      {open && <div className="cart-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onOpen(false) }}>
        <section className="cart-sheet" role="dialog" aria-modal="true" aria-labelledby="cart-title">
          <div className="cart-sheet-grabber" />
          <div className="cart-sheet-heading"><h2 id="cart-title">Votre panier</h2><button type="button" className="icon-button" aria-label="Fermer le panier" onClick={() => onOpen(false)}>×</button></div>
          {children}
        </section>
      </div>}
    </>
  )
}
