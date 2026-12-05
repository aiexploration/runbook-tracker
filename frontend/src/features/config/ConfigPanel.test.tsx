import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {afterEach, describe, expect, it, vi} from 'vitest';
import {ThemeProvider} from '../../shared/theme/ThemeProvider';
import {ConfigPanel} from './ConfigPanel';

function setup() {
  const fetchMock = vi.fn<(url: string, init?: RequestInit) => Promise<Response>>((url) =>
    Promise.resolve(
      new Response(
        JSON.stringify(
          url === '/api/v1/teams' ? [{id: 2, name: 'DB', colour: '#5DCAA5', displayOrder: 1, oncallContact: null}] : [],
        ),
        {status: 200},
      ),
    ),
  );
  vi.stubGlobal('fetch', fetchMock);
  render(
    <QueryClientProvider client={new QueryClient({defaultOptions: {queries: {retry: false}}})}>
      <ThemeProvider>
        <ConfigPanel />
      </ThemeProvider>
    </QueryClientProvider>,
  );
  return fetchMock;
}

type FetchMock = ReturnType<typeof setup>;

/** Waits for a call to the URL (optionally with a method) and returns its parsed JSON body. */
async function bodyOf(fetchMock: FetchMock, url: string, method?: string): Promise<unknown> {
  let init: RequestInit | undefined;
  await waitFor(() => {
    const call = fetchMock.mock.calls.find(([u, i]) => u === url && (!method || i?.method === method));
    expect(call).toBeDefined();
    init = call?.[1];
  });
  return JSON.parse(init?.body as string);
}

describe('ConfigPanel', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('saves a team colour when the picker is left', async () => {
    const fetchMock = setup();
    const picker = await screen.findByLabelText('DB colour');

    fireEvent.change(picker, {target: {value: '#123456'}});
    fireEvent.blur(picker);

    const body = await bodyOf(fetchMock, '/api/v1/teams/2/colour');
    expect(body).toEqual({colour: '#123456'});
  });

  it('saves a status colour for the current skin', async () => {
    const fetchMock = setup();

    fireEvent.change(screen.getByLabelText('Started fill'), {target: {value: '#ffcc99'}});

    const body = await bodyOf(fetchMock, '/api/v1/status-styles/LIGHT', 'PUT');
    expect(body).toEqual({
      styles: [{status: 'STARTED', fill: '#ffcc99', text: '#C2410C'}],
    });
  });

  it('resets status colours for the current skin', async () => {
    const fetchMock = setup();

    await userEvent.click(screen.getByRole('button', {name: 'Reset light status colours'}));

    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([url]) => url === '/api/v1/status-styles/LIGHT/reset')).toBe(true),
    );
  });
});
