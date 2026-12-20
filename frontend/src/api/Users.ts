import { apiFetch } from './Client'

export interface User {
  name: string
  /** false until the account is verified. */
  enabled: boolean
  /** Link to the profile image; absent when the user has none. */
  image?: string
}

/**
 * The API builds links from app.base-url (absolute). The SPA only ever talks to
 * its own origin, so keep the path: this also guarantees the token is never
 * sent to another host.
 */
export function sameOriginPath(url: string): string {
  const u = new URL(url, window.location.origin)
  return u.pathname + u.search
}

export async function fetchUser(selfUrl: string, signal?: AbortSignal): Promise<User> {
  const res = await apiFetch(sameOriginPath(selfUrl), {
    headers: { Accept: 'application/json' },
    signal,
  })
  if (!res.ok) throw new Error(`GET user failed: ${res.status}`)
  return (await res.json()) as User
}