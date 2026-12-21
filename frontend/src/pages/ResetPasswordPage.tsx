import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { InvalidCredentialsError } from '../api/Client'
import { useAuth } from '../auth/AuthContext'
import AuthLayout from '../components/AuthLayout'

type Status = 'verifying' | 'invalid' | 'error'

export default function ResetPasswordPage() {
  const { t, i18n } = useTranslation()
  const { login } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()

  const email = params.get('email')
  const code = params.get('token')

  const [status, setStatus] = useState<Status>(code ? 'verifying' : 'invalid')
  const [attempt, setAttempt] = useState(0)
  // Single-use code + StrictMode double effects in dev: one request only.
  const started = useRef(false)

  useEffect(() => {
    document.title = t('reset.pageTitle')
  }, [t, i18n.resolvedLanguage])

  useEffect(() => {
    if (!email || !code || started.current) return
    started.current = true
    login(email, code, false).then(
      () => navigate('/change-password', { replace: true }),
      (err: unknown) => setStatus(err instanceof InvalidCredentialsError ? 'invalid' : 'error'),
    )
  }, [code, login, navigate, attempt])

  function retry() {
    started.current = false
    setStatus('verifying')
    setAttempt((a) => a + 1)
  }

  return (
    <AuthLayout>
      <header className="paw-header">
        <span className="paw-eyebrow">{t('reset.eyebrow')}</span>
        <h1 className="paw-heading paw-h1">{t(`reset.${status}.heading`)}</h1>
        <p className="paw-subtitle" role={status === 'verifying' ? 'status' : undefined}>
          {t(`reset.${status}.text`)}
        </p>
      </header>

      <div className="paw-newtutor-footer">
        {status === 'invalid' && (
          <Link className="paw-btn paw-btn-primary paw-btn-md" to="/forgot-password">
            {t('reset.invalid.cta')}
          </Link>
        )}
        {status === 'error' && (
          <button type="button" className="paw-btn paw-btn-primary paw-btn-md" onClick={retry}>
            {t('reset.error.cta')}
          </button>
        )}
      </div>
    </AuthLayout>
  )
}