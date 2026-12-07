import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import type {RunbookDto, TeamDto} from '../../shared/api/types';
import {HOUR} from '../../shared/time/zones';
import {step} from '../../test/fixtures';
import {TimelineScreen} from './TimelineScreen';

const FROM = Date.parse('2026-12-04T08:00:00Z');
const runbook: RunbookDto = {id: 1, name: 'Cutover', description: null, windowStart: '2026-12-04T00:00:00Z', windowEnd: '2026-12-05T00:00:00Z'};
const teams: TeamDto[] = [
  {id: 1, name: 'Infra', colour: '#85B7EB', displayOrder: 0, oncallContact: null},
  {id: 7, name: 'Unix', colour: '#ED93B1', displayOrder: 1, oncallContact: null},
];
const steps = [
  step({id: 1, code: 'S-INFRA', teamId: 1, teamName: 'Infra'}),
  step({id: 2, code: 'S-UNIX', teamId: 7, teamName: 'Unix'}),
];

function renderScreen(teamId: number | null): void {
  render(
    <QueryClientProvider client={new QueryClient({defaultOptions: {queries: {retry: false}}})}>
      <TimelineScreen
        runbook={runbook}
        selectedStepId={null}
        onSelect={vi.fn()}
        win={{from: FROM, to: FROM + 8 * HOUR, zone: 'UTC', gridMinutes: 30}}
        onWindowChange={vi.fn()}
        teamId={teamId}
      />
    </QueryClientProvider>,
  );
}

describe('TimelineScreen team filter', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string) =>
        Promise.resolve(new Response(JSON.stringify(url.includes('/teams') ? teams : steps), {status: 200})),
      ),
    );
  });

  afterEach(() => vi.unstubAllGlobals());

  it('draws every team when no team is selected', async () => {
    renderScreen(null);

    expect(await screen.findByRole('button', {name: /S-UNIX/})).toBeInTheDocument();
    expect(screen.getByRole('button', {name: /S-INFRA/})).toBeInTheDocument();
    expect(screen.getByText('Infra')).toBeInTheDocument();
  });

  it('draws only the selected team row and its steps', async () => {
    renderScreen(7);

    expect(await screen.findByRole('button', {name: /S-UNIX/})).toBeInTheDocument();
    expect(screen.queryByRole('button', {name: /S-INFRA/})).not.toBeInTheDocument();
    expect(screen.queryByText('Infra')).not.toBeInTheDocument();
  });
});
