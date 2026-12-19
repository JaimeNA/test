// Thin REST client. Auth is 100% header-based and stateless (no cookies):
//   login   -> Authorization: Basic <base64(user:pass)>  ==> the server answers with
//              X-Access-Token (5 min) and X-Refresh-Token (15 days) RESPONSE headers
//   request -> Authorization: Bearer <access token>
//   expired -> Authorization: Bearer <refresh token>  ==> the server answers with a fresh pair
// (The server tells the two tokens apart by their "type" claim, both go in Authorization.)
 
// Names of the RESPONSE headers that carry the token pair.
export const ACCESS_HEADER = 'X-Access-Token'
export const REFRESH_HEADER = 'X-Refresh-Token'
 
// The API root is public and is where Basic credentials are exchanged for tokens.
export const LOGIN_PATH = '/api'
export const PROBE_PATH = '/api/tutors/1'
 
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
 
export function getTokens(): Tokens {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as Tokens) : {}
  } catch {
    return {}
  }
}
 
export function setTokens(tokens: Tokens): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(tokens))
}
 
export function clearTokens(): void {
  localStorage.removeItem(STORAGE_KEY)
}
 
function storeTokensFrom(response: Response): boolean {
  const access = response.headers.get(ACCESS_HEADER)
  const refresh = response.headers.get(REFRESH_HEADER)
  if (access && refresh) {
    setTokens({ access, refresh })
    return true
  }
  return false
}
 
/** Decode a JWT payload for display only. The server is the one that verifies it. */
export function decodeJwt(token: string): JwtClaims | null {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(payload)) as JwtClaims
  } catch {
    return null
  }
}
 
/** Exchange username/password for a token pair. Throws on failure. */
export async function login(username: string, password: string): Promise<void> {
  // btoa only handles Latin-1; encode as UTF-8 first.
  const bytes = new TextEncoder().encode(`${username}:${password}`)
  const basic = btoa(String.fromCharCode(...bytes))
 
  const res = await fetch(LOGIN_PATH, {
    headers: { Authorization: `Basic ${basic}` },
  })
  if (res.status === 401 || res.status === 403) {
    throw new Error('Invalid username or password.')
  }
  if (!storeTokensFrom(res)) {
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