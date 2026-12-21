import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  ApiError, apiFetch, apiPage, apiRequest, clearTokens, getTokens,
  InvalidCredentialsError, login, parseLinks, setLanguageProvider, setTokens,
} from '../api/Client'

const fetchMock = vi.fn<typeof fetch>()
const sent = (call: number) => new Headers(fetchMock.mock.calls[call][1]?.headers)
const problem = (status: number, body: object) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/problem+json;charset=UTF-8' },
  })

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  setLanguageProvider(() => 'es-AR')
})

afterEach(() => {
  clearTokens()
  fetchMock.mockReset()
  vi.unstubAllGlobals()
})

describe('headers and tokens', () => {
  it('sends Accept-Language on login and on requests', async () => {
    fetchMock.mockResolvedValueOnce(
      new Response(null, { headers: { 'X-Access-Token': 'a', 'X-Refresh-Token': 'r' } }),
    )
    fetchMock.mockResolvedValueOnce(new Response('{}'))
    await login('user', 'pass')
    await apiFetch('/api/x')
    expect(sent(0).get('Accept-Language')).toBe('es-AR')
    expect(sent(1).get('Accept-Language')).toBe('es-AR')
    expect(sent(1).get('Authorization')).toBe('Bearer a')
  })

  it('keeps caller headers, including a Headers instance', async () => {
    fetchMock.mockResolvedValueOnce(new Response('{}'))
    await apiFetch('/api/x', { headers: new Headers({ 'Accept-Language': 'en', Accept: 'a/b' }) })
    expect(sent(0).get('Accept-Language')).toBe('en')
    expect(sent(0).get('Accept')).toBe('a/b')
  })

  it('retries with the refresh token and stores the new pair', async () => {
    setTokens({ access: 'old', refresh: 'r1' }, localStorage)
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 401 }))
    fetchMock.mockResolvedValueOnce(
      new Response('{}', { headers: { 'X-Access-Token': 'new', 'X-Refresh-Token': 'r2' } }),
    )
    await apiFetch('/api/x')
    expect(sent(1).get('Authorization')).toBe('Bearer r1')
    expect(getTokens()).toEqual({ access: 'new', refresh: 'r2' })
  })

  it('reports bad credentials', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 401 }))
    await expect(login('u', 'bad')).rejects.toBeInstanceOf(InvalidCredentialsError)
  })
})

describe('errors', () => {
  it('turns problem+json into ApiError', async () => {
    fetchMock.mockResolvedValueOnce(problem(400, { title: 'Bad', detail: 'Name is required' }))
    const error = await apiRequest('/api/x').catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 400, message: 'Name is required' })
  })

  it('copes with a non-JSON error', async () => {
    fetchMock.mockResolvedValueOnce(new Response('<html>', { status: 502 }))
    await expect(apiRequest('/api/x')).rejects.toMatchObject({ status: 502, problem: null })
  })
})

describe('pagination', () => {
  it('reads items, total and links', async () => {
    fetchMock.mockResolvedValueOnce(
      new Response('[1,2]', {
        headers: {
          'X-Total-Count': '12',
          Link: '<http://backend:8080/api/t?page=2&sort=a,asc>; rel="next", </api/t?page=6>; rel=last',
        },
      }),
    )
    expect(await apiPage('/api/t')).toEqual({
      items: [1, 2],
      total: 12,
      links: { next: '/api/t?page=2&sort=a,asc', last: '/api/t?page=6' },
    })
  })

  it('handles an empty 204', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))
    expect(await apiPage('/api/t')).toEqual({ items: [], total: undefined, links: {} })
  })

  it('handles a missing Link header', () => {
    expect(parseLinks(null)).toEqual({})
  })
})

describe('context path', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
    vi.resetModules()
  })

  it('logs in against the API root under the app base', async () => {
    vi.stubEnv('BASE_URL', '/ctx/')
    vi.resetModules()
    const client = await import('../api/Client')
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 401 }))
    await client.login('u', 'p').catch(() => {})
    expect(fetchMock.mock.calls[0][0]).toBe('/ctx/api')
  })
})