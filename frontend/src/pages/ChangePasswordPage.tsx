import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, Navigate } from 'react-router-dom'
import { RejectedInputError, changePassword } from '../api/Users'
import { useAuth } from '../auth/AuthContext'
import AuthLayout from '../components/AuthLayout'
import PasswordField from '../components/PasswordField'

const PASSWORD_MIN_LENGTH = 8 // keep in sync with the backend validation

interface FieldErrors {
  password?: string
  confirm?: string
}

export default function ChangePasswordPage() {
  const { t, i18n } = useTranslation()
  const { isAuthenticated, user } = useAuth()

  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [done, setDone] = useState(false)

  useEffect(() => {
    document.title = t('newpass.pageTitle')
  }, [t, i18n.resolvedLanguage])

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" state={{ from: '/change-password' }} replace />
  }
  const userId = user.sub

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (submitting) return

    const errors: FieldErrors = {}
    if (!password) errors.password = t('newpass.required.password')
    else if (password.length < PASSWORD_MIN_LENGTH) {
      errors.password = t('newpass.tooShort', { min: PASSWORD_MIN_LENGTH })
    }
    if (!errors.password && confirm !== password) errors.confirm = t('newpass.mismatch')
    setFieldErrors(errors)
    if (errors.password || errors.confirm) return

    setError(null)
    setSubmitting(true)
    try {
      await changePassword(userId, password)
      setDone(true)
    } catch (err) {
      setError(err instanceof RejectedInputError ? t('newpass.errorInvalid') : t('newpass.error'))
    } finally {
      setSubmitting(false)
    }
  }

  if (done) {
    return (
      <AuthLayout>
        <header className="paw-header">
          <span className="paw-eyebrow">{t('newpass.eyebrow')}</span>
          <h1 className="paw-heading paw-h1">{t('newpass.done.heading')}</h1>
          <p className="paw-subtitle" role="status">
            {t('newpass.done.text')}
          </p>
        </header>
        <div className="paw-newtutor-footer">
          <Link className="paw-btn paw-btn-primary paw-btn-md" to="/">
            {t('newpass.done.cta')}
          </Link>
        </div>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout>
      <header className="paw-header">
        <span className="paw-eyebrow">{t('newpass.eyebrow')}</span>
        <h1 className="paw-heading paw-h1">{t('newpass.heading')}</h1>
        <p className="paw-subtitle">{t('newpass.subtitle')}</p>
      </header>

      {error && (
        <div className="paw-alert paw-alert-error" role="alert">
          {error}
        </div>
      )}

      <form className="paw-auth-form" onSubmit={onSubmit} noValidate>
        <div className="paw-field">
          <label className="paw-field-label" htmlFor="newpass-password">
            {t('newpass.passwordLabel')}
          </label>
          <PasswordField
            id="newpass-password"
            value={password}
            onChange={setPassword}
            autoComplete="new-password"
            showLabel={t('login.password.show.ariaLabel')}
            hideLabel={t('login.password.hide.ariaLabel')}
            invalid={!!fieldErrors.password}
            describedBy={fieldErrors.password ? 'newpass-password-error' : undefined}
          />
          {fieldErrors.password && (
            <span id="newpass-password-error" className="paw-field-error">
              {fieldErrors.password}
            </span>
          )}
        </div>

        <div className="paw-field">
          <label className="paw-field-label" htmlFor="newpass-confirm">
            {t('newpass.confirmLabel')}
          </label>
          <PasswordField
            id="newpass-confirm"
            value={confirm}
            onChange={setConfirm}
            autoComplete="new-password"
            showLabel={t('login.password.show.ariaLabel')}
            hideLabel={t('login.password.hide.ariaLabel')}
            invalid={!!fieldErrors.confirm}
            describedBy={fieldErrors.confirm ? 'newpass-confirm-error' : undefined}
          />
          {fieldErrors.confirm && (
            <span id="newpass-confirm-error" className="paw-field-error">
              {fieldErrors.confirm}
            </span>
          )}
        </div>

        <div className="paw-newtutor-footer">
          <button type="submit" className="paw-btn paw-btn-primary paw-btn-md" disabled={submitting}>
            {submitting ? t('newpass.submitting') : t('newpass.submitBtn')}
          </button>
        </div>
      </form>
    </AuthLayout>
  )
}