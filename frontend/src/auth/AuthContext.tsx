import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  AUTH_EVENT,
  decodeJwt,
  getTokens,
  login as apiLogin,
  logout as apiLogout,
  type JwtClaims,
} from '../api/client'

export interface AuthUser {
  /** JWT "sub" claim (the account identifier the API put in the token). */
  sub: string
  roles: string[]
  claims: JwtClaims
}

interface AuthContextValue {
  user: AuthUser | null
  isAuthenticated: boolean
  hasRole: (role: string) => boolean
  login: (email: string, password: string, remember: boolean) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

/**
 * Derive the signed-in user from the stored tokens. Display only: the server
 * verifies every token. Prefers the access token, falls back to the refresh
 * token (a valid session that just needs to be refreshed on the next request).
 */
function readUser(): AuthUser | null {
  const { access, refresh } = getTokens()
  const token = access ?? refresh
  if (!token) return null
  const claims = decodeJwt(token)
  if (!claims) return null
  return { sub: claims.sub ?? '', roles: claims.roles ?? [], claims }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(readUser)

  // Tokens change from client.ts (login, refresh, logout, rejected refresh) and
  // from other tabs ('storage' event): keep React in sync with both.
  useEffect(() => {
    const sync = () => setUser(readUser())
    window.addEventListener(AUTH_EVENT, sync)
    window.addEventListener('storage', sync)
    return () => {
      window.removeEventListener(AUTH_EVENT, sync)
      window.removeEventListener('storage', sync)
    }
  }, [])

  const login = useCallback(async (email: string, password: string, remember: boolean) => {
    await apiLogin(email, password, remember)
  }, [])

  const logout = useCallback(() => apiLogout(), [])

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: user !== null,
      // Spring-style names ("ROLE_TUTOR") and bare ones ("TUTOR") both match.
      hasRole: (role: string) => {
        const bare = role.replace(/^ROLE_/, '')
        return (user?.roles ?? []).some((r) => r.replace(/^ROLE_/, '') === bare)
      },
      login,
      logout,
    }),
    [user, login, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
