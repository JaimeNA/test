import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { RejectedInputError, requestPasswordReset } from '../api/Users'
import AuthLayout from '../components/AuthLayout'

export default function ForgotPasswordPage() {
  const { t, i18n } = useTranslation()

  const [email, setEmail] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [sentTo, setSentTo] = useState<string | null>(null)
  const [fieldError, setFieldError] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    document.title = t('forgot.pageTitle')
  }, [t, i18n.resolvedLanguage])

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (submitting) return

    const trimmed = email.trim()
    if (!trimmed) {
      setFieldError(t('login.required.email'))
      return
    }
    setFieldError(null)
    setError(null)
    setSubmitting(true)
    try {
      await requestPasswordReset(trimmed)
      setSentTo(trimmed)
    } catch (err) {
      if (err instanceof RejectedInputError) setFieldError(t('forgot.invalidEmail'))
      else setError(t('forgot.error'))
    } finally {
      setSubmitting(false)
    }
  }

  if (sentTo) {
    return (
      <AuthLayout>
        <header className="paw-header">
          <span className="paw-eyebrow">{t('forgot.eyebrow')}</span>
          <h1 className="paw-heading paw-h1">{t('forgot.sent.heading')}</h1>
          <p className="paw-subtitle" role="status">
            {t('forgot.sent.text', { email: sentTo })}
          </p>
        </header>
        <div className="paw-newtutor-footer">
          <Link className="paw-btn paw-btn-primary paw-btn-md" to="/login">
            {t('forgot.backToLogin')}
          </Link>
        </div>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout>
      <Link className="paw-auth-back" to="/login">
        {t('forgot.backToLogin')}
      </Link>

      <header className="paw-header">
        <span className="paw-eyebrow">{t('forgot.eyebrow')}</span>
        <h1 className="paw-heading paw-h1">{t('forgot.heading')}</h1>
        <p className="paw-subtitle">{t('forgot.subtitle')}</p>
      </header>

      {error && (
        <div className="paw-alert paw-alert-error" role="alert">
          {error}
        </div>
      )}

      <form className="paw-auth-form" onSubmit={onSubmit} noValidate>
        <div className="paw-field">
          <label className="paw-field-label" htmlFor="forgot-email">
            {t('login.emailLabel')}
          </label>
          <input
            id="forgot-email"
            name="email"
            type="email"
            className={`paw-input${fieldError ? ' paw-input-error' : ''}`}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder={t('login.emailPlaceholder')}
            autoComplete="email"
            aria-invalid={!!fieldError || undefined}
            aria-describedby={fieldError ? 'forgot-email-error' : undefined}
          />
          {fieldError && (
            <span id="forgot-email-error" className="paw-field-error">
              {fieldError}
            </span>
          )}
        </div>

        <div className="paw-newtutor-footer">
          <button type="submit" className="paw-btn paw-btn-primary paw-btn-md" disabled={submitting}>
            {submitting ? t('forgot.submitting') : t('forgot.submitBtn')}
          </button>
        </div>
      </form>
    </AuthLayout>
  )
}