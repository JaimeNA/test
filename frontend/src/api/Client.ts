// Thin REST client. Auth is 100% header-based and stateless (no cookies):
//   login   -> Authorization: Basic <base64(user:pass)>  ==> the server answers with
//              X-Access-Token (5 min) and X-Refresh-Token (15 days) RESPONSE headers
//   request -> Authorization: Bearer <access token>
//   expired -> Authorization: Bearer <refresh token>  ==> the server answers with a fresh pair
// (The server tells the two tokens apart by their "type" claim, both go in Authorization.)
//
// Change vs. the original example: "remember me". Checked -> tokens live in localStorage
// (survive closing the browser); unchecked -> sessionStorage (gone with the tab).
// Every change also fires AUTH_EVENT so React state can follow.

// Names of the RESPONSE headers that carry the token pair.
export const ACCESS_HEADER = 'X-Access-Token'
export const REFRESH_HEADER = 'X-Refresh-Token'

// The API root is public and is where Basic credentials are exchanged for tokens.
export const LOGIN_PATH = '/api'
export const PROBE_PATH = '/api/tutors/1'

export const AUTH_EVENT = 'auth:changed'

const STORAGE_KEY = 'auth.tokens'

export interface Tokens {
  access?: string
  refresh?: string
}

export interface JwtClaims {
  sub?: string
  roles?: string[]
  exp?: number
  iat?: number
  type?: string
  self?: string
}

/** The store that currently holds the tokens (session if it has them, otherwise local). */
function currentStore(): Storage {
  try {
    if (sessionStorage.getItem(STORAGE_KEY)) return sessionStorage
  } catch {
    /* storage unavailable */
  }
  return localStorage
}

export function getTokens(): Tokens {
  try {
    const raw = currentStore().getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as Tokens) : {}
  } catch {
    return {}
  }
}

export function setTokens(tokens: Tokens, store: Storage = currentStore()): void {
  store.setItem(STORAGE_KEY, JSON.stringify(tokens))
  window.dispatchEvent(new Event(AUTH_EVENT))
}

export function clearTokens(): void {
  localStorage.removeItem(STORAGE_KEY)
  sessionStorage.removeItem(STORAGE_KEY)
  window.dispatchEvent(new Event(AUTH_EVENT))
}

function storeTokensFrom(response: Response, store?: Storage): boolean {
  const access = response.headers.get(ACCESS_HEADER)
  const refresh = response.headers.get(REFRESH_HEADER)
  if (access && refresh) {
    setTokens({ access, refresh }, store)
    return true
  }
  return false
}

/** Decode a JWT payload for display only. The server is the one that verifies it. */
export function decodeJwt(token: string): JwtClaims | null {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = new TextDecoder().decode(
      Uint8Array.from(atob(payload), (c) => c.charCodeAt(0)),
    )
    return JSON.parse(json) as JwtClaims
  } catch {
    return null
  }
}

export class InvalidCredentialsError extends Error {
  constructor() {
    super('Invalid username or password.')
    this.name = 'InvalidCredentialsError'
  }
}

/** Exchange username/password for a token pair. Throws on failure. */
export async function login(username: string, password: string, remember = true): Promise<void> {
  // btoa only handles Latin-1; encode as UTF-8 first.
  const bytes = new TextEncoder().encode(`${username}:${password}`)
  const basic = btoa(String.fromCharCode(...bytes))

  const res = await fetch(LOGIN_PATH, {
    headers: { Authorization: `Basic ${basic}` },
  })
  if (res.status === 401 || res.status === 403) {
    throw new InvalidCredentialsError()
  }
  // Drop any previous session first so the new pair lands in the store the user chose.
  clearTokens()
  if (!storeTokensFrom(res, remember ? localStorage : sessionStorage)) {
    throw new Error(
      `The server answered ${res.status} but did not return ${ACCESS_HEADER} / ${REFRESH_HEADER}. ` +
        'If the API is on another origin, it must expose these headers (Access-Control-Expose-Headers).',
    )
  }
}

export async function loginWithToken(code: string, remember = false) {
  const res = await fetch(LOGIN_PATH, {
    headers: { Authorization: `Basic ${code}` },
  })
  if (res.status === 401 || res.status === 403) {
    throw new InvalidCredentialsError()
  }
  // Drop any previous session first so the new pair lands in the store the user chose.
  clearTokens()
  if (!storeTokensFrom(res, remember ? localStorage : sessionStorage)) {
    throw new Error(
      `The server answered ${res.status} but did not return ${ACCESS_HEADER} / ${REFRESH_HEADER}. ` +
        'If the API is on another origin, it must expose these headers (Access-Control-Expose-Headers).',
    )
  }
}

export function logout(): void {
  clearTokens()
}

/**
 * fetch() with the access token attached. On a 401 it retries once using the
 * refresh token, which makes the server issue a new pair.
 */
export async function apiFetch(path: string, options: RequestInit = {}): Promise<Response> {
  const send = (headers: Record<string, string>) =>
    fetch(path, { ...options, headers: { ...(options.headers as Record<string, string>), ...headers } })

  const { access, refresh } = getTokens()
  let res = await send(access ? { Authorization: `Bearer ${access}` } : {})

  if (res.status === 401 && refresh) {
    // Access token missing/expired: present the refresh token; the server
    // answers with a new pair in the response headers.
    res = await send({ Authorization: `Bearer ${refresh}` })
    if (res.status === 401) clearTokens() // refresh token rejected: the session is over
    else storeTokensFrom(res)
  }
  return res
}
