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
 
// The API root lives under the app's context path (Vite's `base`).
export const API_ROOT = `${import.meta.env.BASE_URL.replace(/\/$/, '')}/api`
// The root is public and is where Basic credentials are exchanged for tokens.
export const LOGIN_PATH = API_ROOT
 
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
 
/** RFC 9457 error body. Servers may add their own members (field errors, etc.). */
export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  [extension: string]: unknown
}
 
export class ApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail | null
 
  constructor(status: number, problem: ProblemDetail | null) {
    super(problem?.detail || problem?.title || `Request failed with status ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}
 
/** Parse a problem+json body, or null if the response has none. Leaves the body readable. */
export async function readProblem(res: Response): Promise<ProblemDetail | null> {
  const type = res.headers.get('Content-Type')?.split(';')[0].trim().toLowerCase()
  if (type !== 'application/problem+json') return null
  try {
    const body: unknown = await res.clone().json()
    return body && typeof body === 'object' ? (body as ProblemDetail) : null
  } catch {
    return null
  }
}
 
let languageProvider = (): string | undefined => navigator.languages?.join(', ') || navigator.language
 
/** Override the Accept-Language source, e.g. with the language picked in the UI. */
export function setLanguageProvider(provider: () => string | undefined): void {
  languageProvider = provider
}
 
/** Copy of the given headers plus Accept-Language, unless the caller already set it. */
function withLanguage(init?: HeadersInit): Headers {
  const headers = new Headers(init)
  const language = languageProvider()
  if (language && !headers.has('Accept-Language')) headers.set('Accept-Language', language)
  return headers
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
    headers: withLanguage({ Authorization: `Basic ${basic}` }),
  })
  if (res.status === 401 || res.status === 403) {
    throw new InvalidCredentialsError()
  }
  // Any other problem+json error (e.g. a 500) is reported as such.
  const problem = res.ok ? null : await readProblem(res)
  if (problem) throw new ApiError(res.status, problem)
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
  const send = (authorization?: string) => {
    const headers = withLanguage(options.headers)
    if (authorization) headers.set('Authorization', authorization)
    return fetch(path, { ...options, headers })
  }
 
  const { access, refresh } = getTokens()
  let res = await send(access ? `Bearer ${access}` : undefined)
 
  if (res.status === 401 && refresh) {
    // Access token missing/expired: present the refresh token; the server
    // answers with a new pair in the response headers.
    res = await send(`Bearer ${refresh}`)
    if (res.status === 401) clearTokens() // refresh token rejected: the session is over
    else storeTokensFrom(res)
  }
  return res
}
 
/** apiFetch() that throws ApiError on a non-2xx status. */
export async function apiRequest(path: string, options: RequestInit = {}): Promise<Response> {
  const res = await apiFetch(path, options)
  if (!res.ok) throw new ApiError(res.status, await readProblem(res))
  return res
}
 
export type PageLinks = Partial<Record<'first' | 'prev' | 'next' | 'last', string>>
 
export interface Page<T> {
  items: T[]
  /** From X-Total-Count; undefined if the server did not send it. */
  total?: number
  /** Same-origin paths, ready to pass back to apiPage(). */
  links: PageLinks
}
 
/**
 * Parse an RFC 8288 Link header. URLs are reduced to path + query, so the tokens
 * are never sent to whatever host the header happens to name.
 */
export function parseLinks(header: string | null): PageLinks {
  const links: Record<string, string> = {}
  // Match <url> first: the URL itself may contain commas (?sort=name,asc).
  for (const [, url, params] of (header ?? '').matchAll(/<([^>]*)>([^<]*)/g)) {
    const rel = /;\s*rel\s*=\s*(?:"([^"]*)"|([^\s;,]+))/i.exec(params)
    if (!rel) continue
    const { pathname, search } = new URL(url, window.location.origin)
    for (const name of (rel[1] ?? rel[2]).split(/\s+/)) links[name.toLowerCase()] = pathname + search
  }
  return links
}
 
/** GET one page of a collection, with its Link and X-Total-Count metadata. */
export async function apiPage<T>(path: string, options: RequestInit = {}): Promise<Page<T>> {
  const res = await apiRequest(path, options)
  const count = res.headers.get('X-Total-Count')
  return {
    // 204 is how an empty result is often reported.
    items: res.status === 204 ? [] : ((await res.json()) as T[]),
    total: count === null || Number.isNaN(Number(count)) ? undefined : Number(count),
    links: parseLinks(res.headers.get('Link')),
  }
}
