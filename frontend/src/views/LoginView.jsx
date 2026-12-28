import { useState } from 'react'
import { publicPost } from '../api'
import { setToken } from '../auth'

export default function LoginView({ onLogin }) {
  const [mode, setMode] = useState('login')
  const [fields, setFields] = useState({ email: '', password: '', firstName: '', lastName: '' })
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  const update = (key) => (event) => setFields({ ...fields, [key]: event.target.value })

  const submit = async (event) => {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const response = await publicPost(mode === 'login' ? '/api/auth/login' : '/api/auth/register',
        mode === 'login' ? { email: fields.email, password: fields.password } : fields)
      setToken(response.accessToken)
      onLogin()
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const switchMode = () => {
    setMode(mode === 'login' ? 'register' : 'login')
    setError(null)
  }

  return (
    <main className="auth-page">
      <div className="auth-card">
        <section className="auth-art">
          <a className="brand auth-brand" href="#" aria-label="FoodExpress, accueil"><span className="brand-mark">f</span><span>Food<span>Express</span></span></a>
          <div className="auth-art-copy"><span className="eyebrow">LE BONHEUR, À VOTRE PORTE</span><h1>Un petit creux ?<br /><em>On arrive.</em></h1><p>Vos restaurants préférés, livrés avec le sourire.</p></div>
          <div className="auth-food-art" aria-hidden="true"><div className="auth-food-circle">🍜</div><span className="auth-food-small">🥑</span><i>✦</i><b>✳</b></div>
          <span className="auth-art-note">Frais, local, délicieux.</span>
        </section>
        <section className="auth-form-side">
          <div className="auth-form-inner">
            <span className="eyebrow">{mode === 'login' ? 'HEUREUX DE VOUS REVOIR' : 'BIENVENUE DANS LA FAMILLE'}</span>
            <h2>{mode === 'login' ? 'Bon retour !' : 'Créer un compte'}</h2>
            <p className="auth-subtitle">{mode === 'login' ? 'Connectez-vous pour retrouver vos bonnes adresses.' : 'Quelques infos et le festin peut commencer.'}</p>
            <form onSubmit={submit} className="auth-form">
              {mode === 'register' && <>
                <label>Prénom<input autoComplete="given-name" placeholder="Votre prénom" value={fields.firstName} onChange={update('firstName')} required /></label>
                <label>Nom<input autoComplete="family-name" placeholder="Votre nom" value={fields.lastName} onChange={update('lastName')} required /></label>
              </>}
              <label>Adresse e-mail<input type="email" autoComplete="email" placeholder="vous@exemple.com" value={fields.email} onChange={update('email')} required /></label>
              <label>Mot de passe<input type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} placeholder="8 caractères minimum" value={fields.password} onChange={update('password')} required minLength={mode === 'register' ? 8 : 1} /></label>
              {error && <div className="error-notice auth-error" role="alert">{error}</div>}
              <button type="submit" className="primary-button auth-submit" disabled={submitting}>{submitting ? 'Un instant…' : mode === 'login' ? 'Se connecter' : 'Créer mon compte'} <span>→</span></button>
            </form>
            <p className="auth-switch">{mode === 'login' ? 'Pas encore de compte ?' : 'Déjà parmi nous ?'} <button type="button" onClick={switchMode}>{mode === 'login' ? "S'inscrire" : 'Se connecter'}</button></p>
            <p className="auth-terms">En continuant, vous acceptez nos conditions d’utilisation.</p>
          </div>
        </section>
      </div>
      <footer className="auth-footer">© FoodExpress · De bons repas, de belles journées.</footer>
    </main>
  )
}
