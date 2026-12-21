import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  AUTH_EVENT,
  decodeJwt,
  getTokens,
  login as apiLogin,
  loginWithToken,
  logout as apiLogout,
  type JwtClaims,
} from '../api/Client'
import { fetchUser, type User } from '../api/Users'
import { hasRole as rolesInclude, type RoleName } from './Roles'

export interface AuthUser {
  /** JWT "sub" claim: the user id. */
  sub: string
  roles: string[]
  claims: JwtClaims
}

interface AuthContextValue {
  user: AuthUser | null
  isAuthenticated: boolean
  hasRole: (role: RoleName) => boolean
  /** The user resource behind the token's `self` claim; null until loaded. */
  profile: User | null
  profileLoading: boolean
  /** profile.enabled once loaded, null while unknown. */
  isVerified: boolean | null
  login: (email: string, password: string, remember: boolean) => Promise<void>
  loginWithToken: (token: string, remember: boolean) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

/** Display only: the server verifies every token. */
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
  const [profile, setProfile] = useState<User | null>(null)
  const [profileFailed, setProfileFailed] = useState(false)
  // Bumped by login(): a new session (for instance one that just verified the
  // account) may carry a different `enabled`, so the user is read again.
  const [session, setSession] = useState(0)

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

  // The user lives where the access token's `self` claim says. A token refresh
  // keeps the same `self`, so this does not refetch every 5 minutes.
  const self = user?.claims.self
  useEffect(() => {
    setProfile(null)
    setProfileFailed(false)
    if (!self) return
    const ctrl = new AbortController()
    fetchUser(self, ctrl.signal).then(setProfile, () => {
      if (!ctrl.signal.aborted) setProfileFailed(true)
    })
    return () => ctrl.abort()
  }, [self, session])

  const login = useCallback(async (email: string, password: string, remember: boolean) => {
    await apiLogin(email, password, remember)
    setSession((s) => s + 1)
  }, [])

  const logout = useCallback(() => apiLogout(), [])

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: user !== null,
      hasRole: (role: RoleName) => rolesInclude(user?.roles ?? [], role),
      profile,
      profileLoading: self !== undefined && profile === null && !profileFailed,
      isVerified: profile ? profile.enabled : null,
      login,
      loginWithToken,
      logout,
    }),
    [user, self, profile, profileFailed, login, loginWithToken, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}