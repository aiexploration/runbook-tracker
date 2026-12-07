import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import {HOUR} from '../../shared/time/zones';
import {step} from '../../test/fixtures';
import {Checklist} from './Checklist';

const NOW = Date.parse('2026-12-04T12:00:00Z');
const iso = (t: number) => new Date(t).toISOString();

function renderChecklist(onSelect = vi.fn(), teamId: number | null = null) {
  render(
    <QueryClientProvider client={new QueryClient({defaultOptions: {queries: {retry: false}}})}>
      <Checklist runbookId={1} zone="UTC" selectedStepId={null} onSelect={onSelect} teamId={teamId} />
    </QueryClientProvider>,
  );
  return onSelect;
}

describe('Checklist', () => {
  beforeEach(() => {
    vi.useFakeTimers({toFake: ['Date']});
    vi.setSystemTime(NOW);
    const steps = [
      step({id: 1, code: 'S-NOW', plannedStart: iso(NOW - HOUR), plannedEnd: iso(NOW + HOUR), status: 'STARTED', displayStatus: 'STARTED', allowedActions: ['COMPLETE', 'POSTPONE', 'FAIL']}),
      step({id: 2, code: 'S-OLD', plannedStart: iso(NOW - 6 * HOUR), plannedEnd: iso(NOW - 5 * HOUR), status: 'POSTPONED', displayStatus: 'POSTPONED', statusComment: 'Lock held', allowedActions: ['START', 'SKIP']}),
      step({id: 3, code: 'S-UNIX', teamId: 7, teamName: 'Unix', plannedStart: iso(NOW + HOUR), plannedEnd: iso(NOW + 2 * HOUR)}),
    ];
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify(steps), {status: 200})));
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('lists steps around now first, then the rest, each with its own actions', async () => {
    renderChecklist();

    await screen.findByRole('button', {name: 'S-NOW'});
    const aroundNow = screen.getByRole('table', {name: /last 2 hours and next 2 hours/});
    expect(within(aroundNow).getByText('S-NOW')).toBeInTheDocument();
    expect(within(aroundNow).getByRole('button', {name: 'Complete'})).toBeInTheDocument();

    expect(within(aroundNow).getByText('S-UNIX')).toBeInTheDocument();
    const others = screen.getByRole('table', {name: /All other steps \(1\)/});
    expect(within(others).getByText('S-OLD')).toBeInTheDocument();
    expect(within(others).getByText(/Lock held/)).toBeInTheDocument();
    expect(within(others).getByRole('button', {name: 'Start'})).toBeInTheDocument();
    expect(screen.getByText('Page 1 of 1')).toBeInTheDocument();
  });

  it('selects a step from its code', async () => {
    const onSelect = renderChecklist();

    await userEvent.click(await screen.findByRole('button', {name: 'S-OLD'}));

    expect(onSelect).toHaveBeenCalledWith(2);
  });

  it('shows only the selected team in both tables', async () => {
    renderChecklist(vi.fn(), 7);

    await screen.findByRole('button', {name: 'S-UNIX'});
    expect(screen.queryByRole('button', {name: 'S-NOW'})).not.toBeInTheDocument();
    expect(screen.queryByRole('button', {name: 'S-OLD'})).not.toBeInTheDocument();
    expect(screen.getByRole('table', {name: /All other steps \(0\)/})).toBeInTheDocument();
  });
});
