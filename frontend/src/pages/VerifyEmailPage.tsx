import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router-dom'
import { InvalidCredentialsError } from '../api/Client'
import { useAuth } from '../auth/AuthContext'
import AuthLayout from '../components/AuthLayout'

type Status = 'verifying' | 'success' | 'invalid' | 'error'

export default function VerifyEmailPage() {
  const { t, i18n } = useTranslation()
  const { loginWithToken } = useAuth()
  const [params] = useSearchParams()

  const code = params.get('token')
  const hasParams = !!code

  const [status, setStatus] = useState<Status>(hasParams ? 'verifying' : 'invalid')
  const [attempt, setAttempt] = useState(0)
  // The code is single-use and StrictMode runs effects twice in dev: the ref
  // survives that simulated remount, so only one request is ever sent.
  const started = useRef(false)

  useEffect(() => {
    document.title = t('verify.pageTitle')
  }, [t, i18n.resolvedLanguage])

  useEffect(() => {
    if (!code || started.current) return
    started.current = true
    
    loginWithToken(code, false).then(
      () => setStatus('success'),
      (err: unknown) => setStatus(err instanceof InvalidCredentialsError ? 'invalid' : 'error'),
    )
  }, [code, loginWithToken, attempt])

  function retry() {
    started.current = false
    setStatus('verifying')
    setAttempt((a) => a + 1)
  }

  return (
    <AuthLayout>
      <header className="paw-header">
        <span className="paw-eyebrow">{t('verify.eyebrow')}</span>
        <h1 className="paw-heading paw-h1">{t(`verify.${status}.heading`)}</h1>
        <p className="paw-subtitle" role={status === 'verifying' ? 'status' : undefined}>
          {t(`verify.${status}.text`)}
        </p>
      </header>

      <div className="paw-newtutor-footer">
        {status === 'success' && (
          <Link className="paw-btn paw-btn-primary paw-btn-md" to="/">
            {t('verify.success.cta')}
          </Link>
        )}
        {status === 'invalid' && (
          <Link className="paw-btn paw-btn-primary paw-btn-md" to="/login">
            {t('verify.invalid.cta')}
          </Link>
        )}
        {status === 'error' && (
          <button type="button" className="paw-btn paw-btn-primary paw-btn-md" onClick={retry}>
            {t('verify.error.cta')}
          </button>
        )}
      </div>
    </AuthLayout>
  )
}