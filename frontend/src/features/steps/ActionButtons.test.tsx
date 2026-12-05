import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {afterEach, describe, expect, it, vi} from 'vitest';
import {step} from '../../test/fixtures';
import {ActionButtons} from './ActionButtons';

function mockFetch(status: number, body: unknown) {
  const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify(body), {status}));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderButtons(s = step(), onDone = vi.fn()) {
  render(
    <QueryClientProvider client={new QueryClient({defaultOptions: {mutations: {retry: false}}})}>
      <ActionButtons runbookId={1} step={s} onDone={onDone} />
    </QueryClientProvider>,
  );
  return onDone;
}

describe('ActionButtons', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('sends Start with the version the user saw', async () => {
    const fetchMock = mockFetch(200, step({status: 'STARTED', version: 4}));
    const onDone = renderButtons(step({version: 3}));

    await userEvent.click(screen.getByRole('button', {name: 'Start'}));

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/v1/steps/1/actions');
    expect(JSON.parse(init.body as string)).toEqual({action: 'START', version: 3});
    expect(onDone).toHaveBeenCalled();
  });

  it('asks for an optional comment before postponing', async () => {
    const fetchMock = mockFetch(200, step({status: 'POSTPONED'}));
    renderButtons(step({status: 'STARTED', allowedActions: ['COMPLETE', 'POSTPONE', 'FAIL']}));

    await userEvent.click(screen.getByRole('button', {name: 'Postpone'}));
    expect(fetchMock).not.toHaveBeenCalled();
    await userEvent.type(screen.getByLabelText('Comment'), 'Lock held by month-end job');
    await userEvent.click(screen.getByRole('button', {name: 'Postpone'}));

    expect(JSON.parse(fetchMock.mock.calls[0][1].body as string)).toEqual({
      action: 'POSTPONE',
      comment: 'Lock held by month-end job',
      version: 0,
    });
  });

  it('lets the user send Failed without a comment', async () => {
    const fetchMock = mockFetch(200, step({status: 'FAILED'}));
    renderButtons(step({status: 'STARTED', allowedActions: ['COMPLETE', 'POSTPONE', 'FAIL']}));

    await userEvent.click(screen.getByRole('button', {name: 'Failed'}));
    await userEvent.click(screen.getByRole('button', {name: 'Mark failed'}));

    expect(JSON.parse(fetchMock.mock.calls[0][1].body as string)).toEqual({action: 'FAIL', version: 0});
  });

  it('explains a stale update', async () => {
    mockFetch(409, {code: 'STALE_UPDATE', message: 'changed', details: []});
    renderButtons();

    await userEvent.click(screen.getByRole('button', {name: 'Start'}));

    expect(await screen.findByRole('alert')).toHaveTextContent('Someone else changed this step');
  });
});
