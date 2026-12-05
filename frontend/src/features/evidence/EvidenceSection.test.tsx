import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {afterEach, describe, expect, it, vi} from 'vitest';
import {formatSize} from './api';
import {EvidenceSection} from './EvidenceSection';

const LAG = {
  id: 3,
  stepId: 7,
  fileName: 'lag.png',
  contentType: 'image/png',
  sizeBytes: 2048,
  sha256: 'abc',
  uploadedBy: 'r.patel',
  uploadedAt: '2026-12-04T10:00:00Z',
};

function renderSection(required = true) {
  render(
    <QueryClientProvider client={new QueryClient({defaultOptions: {queries: {retry: false}, mutations: {retry: false}}})}>
      <EvidenceSection stepId={7} zone="UTC" required={required} />
    </QueryClientProvider>,
  );
}

describe('EvidenceSection', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('lists evidence with a download link and marks required evidence as provided', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify([LAG]), {status: 200})));
    renderSection();

    const link = await screen.findByRole('link', {name: 'lag.png'});
    expect(link).toHaveAttribute('href', '/api/v1/evidence/3/content');
    expect(screen.getByText(/2 KB · r.patel/)).toBeInTheDocument();
    expect(screen.getByText('· provided')).toBeInTheDocument();
  });

  it('uploads chosen files as multipart form data', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(new Response('[]', {status: 200}))
      .mockResolvedValue(new Response(JSON.stringify([LAG]), {status: 201}));
    vi.stubGlobal('fetch', fetchMock);
    renderSection();
    expect(await screen.findByText('· required')).toBeInTheDocument();

    await userEvent.upload(screen.getByLabelText('Add evidence'), new File(['x'], 'lag.png', {type: 'image/png'}));

    const [url, init] = fetchMock.mock.calls[1];
    expect(url).toBe('/api/v1/steps/7/evidence');
    expect(init.method).toBe('POST');
    expect((init.body as FormData).getAll('files')).toHaveLength(1);
  });

  it('refuses files over 20 MB before uploading', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response('[]', {status: 200}));
    vi.stubGlobal('fetch', fetchMock);
    renderSection(false);
    const big = new File(['x'], 'dump.log');
    Object.defineProperty(big, 'size', {value: 21 * 1024 * 1024});

    await userEvent.upload(screen.getByLabelText('Add evidence'), big);

    expect(await screen.findByRole('alert')).toHaveTextContent('dump.log is larger than 20 MB');
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('formats sizes', () => {
    expect(formatSize(12)).toBe('12 B');
    expect(formatSize(340 * 1024)).toBe('340 KB');
    expect(formatSize(1.25 * 1024 * 1024)).toBe('1.3 MB');
  });
});
