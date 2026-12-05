import {afterEach, describe, expect, it, vi} from 'vitest';
import {ApiError, http, setCurrentUser} from './http';

function respond(status: number, body: unknown): void {
  vi.stubGlobal(
    'fetch',
    vi.fn().mockResolvedValue(
      new Response(body === undefined ? null : JSON.stringify(body), {status}),
    ),
  );
}

describe('http', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    localStorage.clear();
  });

  it('prefixes /api, sends the user header and parses JSON', async () => {
    respond(200, {ok: true});
    setCurrentUser('r.patel');

    const result = await http<{ok: boolean}>('/v1/teams');

    expect(result).toEqual({ok: true});
    const [url, init] = vi.mocked(fetch).mock.calls[0];
    expect(url).toBe('/api/v1/teams');
    expect(new Headers(init?.headers).get('X-User')).toBe('r.patel');
  });

  it('throws ApiError with the backend code and details', async () => {
    respond(409, {code: 'ACTION_NOT_ALLOWED', message: 'Cannot complete', details: ['x']});

    await expect(http('/v1/steps/1/actions', {method: 'POST', body: '{}'})).rejects.toMatchObject({
      status: 409,
      code: 'ACTION_NOT_ALLOWED',
      message: 'Cannot complete',
      details: ['x'],
    });
  });

  it('falls back to an HTTP code when the body is not JSON', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('oops', {status: 502})));

    const error = await http('/v1/teams').catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).code).toBe('HTTP_502');
  });

  it('defaults the user when none is set', async () => {
    respond(200, []);

    await http('/v1/teams');

    const [, init] = vi.mocked(fetch).mock.calls[0];
    expect(new Headers(init?.headers).get('X-User')).toBe('demo.user');
  });
});
