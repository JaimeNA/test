import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import * as api from './api'
import type { JwtClaims } from './api'

export type AuthStatus = 'checking' | 'authenticated' | 'unauthenticated' | 'error'

interface AuthState {
  status: AuthStatus
  httpStatus: number | null
  message: string
}

export interface AuthContextValue extends AuthState {
  claims: JwtClaims | null
  check: () => Promise<void>
  login: (username: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ status: 'checking', httpStatus: null, message: '' })
  const [tick, setTick] = useState(0) // bumps whenever tokens may have changed

  const check = useCallback(async () => {
    setState((s) => ({ ...s, status: 'checking' }))
    try {
      const res = await api.apiFetch(api.PROBE_PATH)
      const httpStatus = res.status
      if (res.status === 401) {
        setState({ status: 'unauthenticated', httpStatus, message: 'The server rejected the credentials (401).' })
      } else if (res.ok) {
        setState({ status: 'authenticated', httpStatus, message: `GET ${api.PROBE_PATH} succeeded.` })
      } else if (res.status === 403 || res.status === 404) {
        // The request got past authentication; the resource itself is the problem.
        const why = res.status === 403 ? 'forbidden for this user' : 'not found'
        setState({ status: 'authenticated', httpStatus, message: `Authenticated, but ${api.PROBE_PATH} is ${why}.` })
      } else {
        setState({ status: 'error', httpStatus, message: `Unexpected response ${res.status}.` })
      }
    } catch (e) {
      const reason = e instanceof Error ? e.message : String(e)
      setState({ status: 'error', httpStatus: null, message: `Could not reach the API: ${reason}` })
    }
    setTick((t) => t + 1)
  }, [])

  useEffect(() => {
    void check()
  }, [check])

  const login = useCallback(
    async (username: string, password: string) => {
      await api.login(username, password)
      await check()
    },
    [check],
  )

  const logout = useCallback(() => {
    api.logout()
    setState({ status: 'unauthenticated', httpStatus: null, message: 'Logged out.' })
    setTick((t) => t + 1)
  }, [])

  const value = useMemo<AuthContextValue>(() => {
    // tick forces re-reading tokens from storage after a check/refresh
    void tick
    const { access } = api.getTokens()
    return { ...state, claims: access ? api.decodeJwt(access) : null, check, login, logout }
  }, [state, tick, check, login, logout])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
