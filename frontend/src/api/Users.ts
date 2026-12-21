import { apiFetch } from './Client'

export const USER_FORGOT_PASSWORD_TYPE = 'application/vnd.parla.user-forgot-password.v1+json'
export const USER_RESET_PASSWORD_TYPE = 'application/vnd.parla.user-reset-password.v1+json'
export const USERS_PATH = '/api/users'

export interface User {
  name: string
  /** false until the account is verified. */
  enabled: boolean
  /** Link to the profile image; absent when the user has none. */
  image?: string
}

export class RejectedInputError extends Error {
  constructor() {
    super('The server rejected the submitted data.')
    this.name = 'RejectedInputError'
  }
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

/** POST /api/users with the user-password media type. Public, so no credentials. */
export async function requestPasswordReset(email: string, signal?: AbortSignal): Promise<void> {
  const res = await fetch(USERS_PATH, {
    method: 'POST',
    headers: { 'Content-Type': USER_FORGOT_PASSWORD_TYPE },
    body: JSON.stringify({ email }),
    signal,
  })

  if (res.status === 400) throw new RejectedInputError()
  if (!res.ok) throw new Error(`Password reset request failed (${res.status})`)
}

/** PUT /api/users/{id} with the same media type and { password }. Only function to change if it differs. */
export async function changePassword(userId: string, password: string): Promise<void> {
  const res = await apiFetch(`${USERS_PATH}/${encodeURIComponent(userId)}`, {
    method: 'PUT',
    headers: { 'Content-Type': USER_RESET_PASSWORD_TYPE },
    body: JSON.stringify({ password }),
  })
  if (res.status === 400) throw new RejectedInputError()
  if (!res.ok) throw new Error(`Password change failed (${res.status})`)
}