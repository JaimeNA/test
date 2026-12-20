import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { useTranslation } from 'react-i18next'
import logo from '../assets/images/logo.svg'

/**
 * Site-wide navbar (port of navbar.tag). Auth-aware links come from the JWT roles
 * instead of <sec:authorize>. Active section = path comparison, as before.
 *
 * Not ported yet (needs endpoints/pages that do not exist in the SPA): the
 * notification bell and the avatar image (`currentUser.profileImageId`), so the
 * avatar shows the initial of the token's subject.
 */
export default function Navbar() {
  const { t } = useTranslation()
  const { pathname, search } = useLocation()
  const { isAuthenticated, hasRole, user } = useAuth()

  const tab = new URLSearchParams(search).get('tab')
  const isClasses = pathname === '/classes'
  const active = (on: boolean) => (on ? ' paw-navbar-link-active' : '')
  const current = (on: boolean) => (on ? ({ 'aria-current': 'page' } as const) : {})

  const initial = (user?.sub ?? '').charAt(0).toUpperCase()

  return (
    <nav className="paw-navbar">
      <div className="paw-navbar-inner">
        <div className="paw-navbar-start">
          <Link className="paw-navbar-brand" to="/">
            <img src={logo} alt="" width={32} height={32} />
            <span>Parla</span>
          </Link>
        </div>
        <div className="paw-navbar-links">
          <div className="paw-navbar-sections">
            {isAuthenticated && (
              <>
                <Link
                  className={`paw-navbar-link${active(isClasses && tab !== 'TUTOR')}`}
                  {...current(isClasses && tab !== 'TUTOR')}
                  to="/classes?tab=STUDENT"
                >
                  {t('nav.myTutors')}
                </Link>
                {hasRole('TUTOR') ? (
                  <Link
                    className={`paw-navbar-link${active(isClasses && tab === 'TUTOR')}`}
                    {...current(isClasses && tab === 'TUTOR')}
                    to="/classes?tab=TUTOR"
                  >
                    {t('nav.myStudents')}
                  </Link>
                ) : (
                  <Link
                    className={`paw-navbar-link${active(pathname === '/new-tutor')}`}
                    {...current(pathname === '/new-tutor')}
                    to="/new-tutor"
                  >
                    {t('nav.becomeTutor')}
                  </Link>
                )}
                {hasRole('ADMIN') && (
                  <Link
                    className={`paw-navbar-link${active(pathname === '/admin')}`}
                    {...current(pathname === '/admin')}
                    to="/admin"
                  >
                    {t('nav.admin')}
                  </Link>
                )}
              </>
            )}
          </div>

          {!isAuthenticated && (
            <>
              <Link className={`paw-navbar-link${active(pathname === '/login')}`} to="/login">
                {t('nav.login')}
              </Link>
              <Link className={`paw-navbar-link${active(pathname === '/register')}`} to="/register">
                {t('nav.register')}
              </Link>
            </>
          )}

          {isAuthenticated && (
            <>
              {!hasRole('UNVERIFIED') && (
                <Link
                  className={`paw-navbar-avatar-toggle${active(pathname.startsWith('/calendar'))}`}
                  {...current(pathname.startsWith('/calendar'))}
                  to="/calendar"
                  aria-label={t('calendar.navbar.aria')}
                >
                  <svg
                    width="18"
                    height="18"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    aria-hidden="true"
                    focusable="false"
                  >
                    <rect x="3" y="4" width="18" height="18" rx="2" ry="2" />
                    <line x1="16" y1="2" x2="16" y2="6" />
                    <line x1="8" y1="2" x2="8" y2="6" />
                    <line x1="3" y1="10" x2="21" y2="10" />
                  </svg>
                </Link>
              )}
              <Link className="paw-navbar-avatar-toggle" to="/profile" aria-label={t('nav.myProfile')}>
                <span className="paw-navbar-avatar-initial">{initial}</span>
              </Link>
            </>
          )}
        </div>
      </div>
    </nav>
  )
}
