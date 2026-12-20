import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { InvalidCredentialsError } from '../api/Client'
import { useAuth } from '../auth/AuthContext'
import Footer from '../components/Footer'
import Navbar from '../components/Navbar'
import PasswordField from '../components/PasswordField'

interface LocationState {
  /** Where the user was heading before being sent here (set by a route guard). */
  from?: string
  /** Flash message key, e.g. after registering. */
  message?: string
  loggedOut?: boolean
}

export default function LoginPage() {
  const { t, i18n } = useTranslation()
  const { login, isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const state = (location.state ?? {}) as LocationState

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [rememberMe, setRememberMe] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<{ email?: string; password?: string }>({})

  // Re-run when the language changes so the tab title follows.
  useEffect(() => {
    document.title = t('login.pageTitle')
  }, [t, i18n.resolvedLanguage])

  // Already signed in: nothing to do here.
  if (isAuthenticated && !submitting) {
    return <Navigate to={state.from ?? '/'} replace />
  }

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (submitting) return

    const errors: { email?: string; password?: string } = {}
    if (!email.trim()) errors.email = t('login.required.email')
    if (!password) errors.password = t('login.required.password')
    setFieldErrors(errors)
    if (errors.email || errors.password) return

    setError(null)
    setSubmitting(true)
    try {
      await login(email.trim(), password, rememberMe)
      navigate(state.from ?? '/', { replace: true })
    } catch (err) {
      setError(err instanceof InvalidCredentialsError ? t('login.error') : t('login.errorGeneric'))
      setSubmitting(false)
    }
  }

  return (
    <>
      <Navbar />
      <div className="paw-container">
        <div className="paw-auth-wrap">
          <div className="paw-auth-card">
            {state.message && (
              <div className="paw-form-success" role="status">
                {state.message}
              </div>
            )}
            {state.loggedOut && (
              <div className="paw-form-success" role="status">
                {t('login.logoutSuccess')}
              </div>
            )}

            <Link className="paw-auth-back" to="/">
              {t('login.to.home')}
            </Link>

            <header className="paw-header">
              <span className="paw-eyebrow">{t('login.eyebrow')}</span>
              <h1 className="paw-heading paw-h1">{t('login.heading')}</h1>
              <p className="paw-subtitle">{t('login.subtitle')}</p>
            </header>

            {error && (
              <div className="paw-alert paw-alert-error" role="alert">
                {error}
              </div>
            )}

            <form id="login-form" className="paw-auth-form" onSubmit={onSubmit} noValidate>
              <div className="paw-field">
                <label className="paw-field-label" htmlFor="login-email">
                  {t('login.emailLabel')}
                </label>
                <input
                  id="login-email"
                  name="email"
                  type="email"
                  className={`paw-input${fieldErrors.email ? ' paw-input-error' : ''}`}
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder={t('login.emailPlaceholder')}
                  autoComplete="email"
                  aria-invalid={!!fieldErrors.email || undefined}
                  aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
                />
                {fieldErrors.email && (
                  <span id="login-email-error" className="paw-field-error">
                    {fieldErrors.email}
                  </span>
                )}
              </div>

              <div className="paw-field">
                <label className="paw-field-label" htmlFor="login-password">
                  {t('login.passwordLabel')}
                </label>
                <PasswordField
                  id="login-password"
                  value={password}
                  onChange={setPassword}
                  placeholder={t('login.passwordPlaceholder')}
                  autoComplete="current-password"
                  showLabel={t('login.password.show.ariaLabel')}
                  hideLabel={t('login.password.hide.ariaLabel')}
                  invalid={!!fieldErrors.password}
                  describedBy={fieldErrors.password ? 'login-password-error' : undefined}
                />
                {fieldErrors.password && (
                  <span id="login-password-error" className="paw-field-error">
                    {fieldErrors.password}
                  </span>
                )}
              </div>

              <div className="paw-field paw-field-inline">
                <label className="paw-checkbox-label" htmlFor="login-remember">
                  <input
                    id="login-remember"
                    name="rememberMe"
                    type="checkbox"
                    className="paw-checkbox"
                    checked={rememberMe}
                    onChange={(e) => setRememberMe(e.target.checked)}
                  />
                  {t('login.rememberMe')}
                </label>
                <Link className="paw-inline-link" to="/forgot-password">
                  {t('login.forgotPassword')}
                </Link>
              </div>

              <div className="paw-newtutor-footer">
                <button
                  type="submit"
                  className="paw-btn paw-btn-primary paw-btn-md"
                  id="login-submit"
                  disabled={submitting}
                >
                  {submitting ? t('login.submitting') : t('login.submitBtn')}
                </button>
              </div>
            </form>

            <p className="paw-auth-footer">
              {t('login.noAccount')}
              <Link to="/register">{t('login.registerLink')}</Link>
            </p>
          </div>
        </div>
      </div>
      <Footer />
    </>
  )
}
