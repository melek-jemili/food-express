export default function Header({ email, tabs, current, onTab, onLogout }) {
  return (
    <header className="app-header">
      <a className="brand" href="#" aria-label="FoodExpress, accueil">
        <span className="brand-mark" aria-hidden="true">f</span>
        <span>Food<span>Express</span></span>
      </a>
      <nav className="role-tabs" aria-label="Espace utilisateur">
        {tabs.map(([role, label]) => (
          <button type="button" key={role} className={current?.[0] === role ? 'selected' : ''} aria-current={current?.[0] === role ? 'page' : undefined} onClick={() => onTab(role)}>
            {label}
          </button>
        ))}
      </nav>
      <div className="account-area">
        <span className="user-avatar" aria-hidden="true">{(email || '?').slice(0, 1).toUpperCase()}</span>
        <span className="user-email">{email}</span>
        <button type="button" className="logout-button" onClick={onLogout}>Déconnexion</button>
      </div>
    </header>
  )
}
