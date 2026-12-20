import { useEffect } from 'react'
import { Trans, useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import Footer from '../components/Footer'
import Navbar from '../components/Navbar'

/** Placeholder so the login redirect has somewhere to land. Replace with the tutor listing. */
export default function HomePage() {
  const { t } = useTranslation()
  const { user, profile, profileLoading, isVerified, isAuthenticated, logout } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    document.title = 'Parla'
  }, [])

  return (
    <>
      <Navbar />
      <div className="paw-container">
        <header className="paw-header">
          <span className="paw-eyebrow">{t('home.eyebrow')}</span>
          <h1 className="paw-heading paw-h1">Parla</h1>
        </header>
        {isAuthenticated ? (
          <>
            <p>
              <Trans
                i18nKey="home.signedInAs"
                values={{
                  name: profile?.name ?? user?.sub,
                  roles: user?.roles.length ? user.roles.join(', ') : t('home.noRoles'),
                }}
                components={{ 1: <strong /> }}
              />
            </p>
            {/* TEMP debug: delete once the verification flow works */}
            <pre>{JSON.stringify({ self: user?.claims.self, isVerified, profileLoading, profile }, null, 2)}</pre>
            <div>
              <button
                type="button"
                className="paw-btn paw-btn-ghost paw-btn-md"
                onClick={() => {
                  logout()
                  navigate('/login', { state: { loggedOut: true } })
                }}
              >
                {t('nav.logout')}
              </button>
            </div>
          </>
        ) : (
          <p>
            <Trans
              i18nKey="home.loginPrompt"
              components={{ 1: <Link className="paw-inline-link" to="/login" /> }}
            />
          </p>
        )}
      </div>
      <Footer />
    </>
  )
}