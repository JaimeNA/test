import { Link } from 'react-router-dom'
import { useAuth } from '../AuthContext'
import type { AuthStatus } from '../AuthContext'
import { PROBE_PATH } from '../api'

const LABELS: Record<AuthStatus, string> = {
  checking: 'Checking…',
  authenticated: 'Authenticated',
  unauthenticated: 'Not authenticated',
  error: 'Could not determine',
}

export default function Home() {
  const { status, httpStatus, message, claims, check, logout } = useAuth()

  return (
    <main className="card">
      <h1>Home</h1>

      <p>
        <span className={`badge ${status}`}>{LABELS[status]}</span>
      </p>
      <p className="muted">
        Checked with <code>GET {PROBE_PATH}</code>
        {httpStatus != null && <> → HTTP {httpStatus}</>}
      </p>
      {message && <p>{message}</p>}

      {claims && status === 'authenticated' && (
        <dl>
          <dt>User id</dt>
          <dd>{claims.sub}</dd>
          <dt>Roles</dt>
          <dd>{(claims.roles ?? []).join(', ') || '—'}</dd>
          <dt>Access token expires</dt>
          <dd>{claims.exp ? new Date(claims.exp * 1000).toLocaleTimeString() : '—'}</dd>
        </dl>
      )}

      <div className="row">
        <button onClick={() => void check()} disabled={status === 'checking'}>Re-check</button>
        {status === 'authenticated' ? (
          <button className="secondary" onClick={logout}>Log out</button>
        ) : (
          <Link className="button" to="/login">Go to login</Link>
        )}
      </div>
    </main>
  )
}
