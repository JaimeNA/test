import { useEffect } from 'react'
import { useTranslation } from 'react-i18next'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import AuthLayout from '../components/AuthLayout'

// No resend endpoint: logging in with an unverified account already makes
// the server mail a new code, so "resend" is just logging in again.
export default function VerificationPendingPage() {
  const { t, i18n } = useTranslation()
  const { isAuthenticated, profileLoading, isVerified, logout } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    document.title = t('pending.pageTitle')
  }, [t, i18n.resolvedLanguage])

  if (!isAuthenticated) return <Navigate to="/login" replace />
  if (profileLoading) return null
  if (isVerified !== false) return <Navigate to="/" replace />

  function backToLogin() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <AuthLayout>
      <header className="paw-header">
        <span className="paw-eyebrow">{t('pending.eyebrow')}</span>
        <h1 className="paw-heading paw-h1">{t('pending.heading')}</h1>
        <p className="paw-subtitle">{t('pending.text')}</p>
      </header>

      <div className="paw-modal-notice" role="note">
        <span className="paw-modal-notice-text">{t('pending.resend')}</span>
      </div>

      <div className="paw-newtutor-footer">
        <button type="button" className="paw-btn paw-btn-ghost paw-btn-md" onClick={backToLogin}>
          {t('pending.loginBtn')}
        </button>
      </div>
    </AuthLayout>
  )
}