import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {describe, expect, it, vi} from 'vitest';
import type {StepDto, TeamDto} from '../../shared/api/types';
import {step} from '../../test/fixtures';
import {HOUR} from '../../shared/time/zones';
import {TimelineGrid} from './TimelineGrid';

const FROM = Date.parse('2026-12-04T08:00:00Z');
const teams: TeamDto[] = [
  {id: 1, name: 'Infra', colour: '#85B7EB', displayOrder: 0, oncallContact: null},
  {id: 2, name: 'DB', colour: '#5DCAA5', displayOrder: 1, oncallContact: null},
];

function renderGrid(steps: StepDto[], now = FROM + 2 * HOUR, onSelect = vi.fn()): void {
  render(
    <TimelineGrid
      runbookId={1}
      popoverOpen={false}
      onClosePopover={vi.fn()}
      win={{from: FROM, to: FROM + 8 * HOUR, zone: 'UTC', gridMinutes: 30}}
      now={now}
      teams={teams}
      steps={steps}
      selectedStepId={null}
      onSelect={onSelect}
    />,
  );
}

describe('TimelineGrid', () => {
  it('shows a row per team and a bar per visible step', () => {
    renderGrid([step({}), step({id: 2, code: 'S-999', plannedStart: '2026-12-05T09:00:00Z', plannedEnd: '2026-12-05T10:00:00Z'})]);

    expect(screen.getByText('Infra')).toBeInTheDocument();
    expect(screen.getByRole('button', {name: /S-001/})).toBeInTheDocument();
    expect(screen.queryByRole('button', {name: /S-999/})).not.toBeInTheDocument();
  });

  it('positions bars by planned time', () => {
    renderGrid([step({})]);

    expect(screen.getByRole('button', {name: /S-001/})).toHaveStyle({left: '12.5%'});
  });

  it('marks the bar with its display status', () => {
    renderGrid([step({displayStatus: 'COMPLETED_LATE'})]);

    const bar = screen.getByRole('button', {name: /Completed late/});
    expect(bar).toHaveAttribute('data-status', 'COMPLETED_LATE');
    expect(bar).toHaveTextContent('✓ S-001');
  });

  it('draws the dotted now line only inside the window', () => {
    renderGrid([], FROM + 2 * HOUR);
    expect(screen.getByTestId('now-line')).toHaveStyle({left: '25%'});
  });

  it('hides the now line outside the window', () => {
    renderGrid([], FROM - HOUR);
    expect(screen.queryByTestId('now-line')).not.toBeInTheDocument();
  });

  it('selects a step on click', async () => {
    const onSelect = vi.fn();
    renderGrid([step({id: 7})], FROM, onSelect);

    await userEvent.click(screen.getByRole('button', {name: /S-001/}));

    expect(onSelect).toHaveBeenCalledWith(7);
  });

  it('opens the popover below the bar when the team filter leaves a single row', () => {
    render(
      <QueryClientProvider client={new QueryClient()}>
        <TimelineGrid
          runbookId={1}
          popoverOpen
          onClosePopover={vi.fn()}
          win={{from: FROM, to: FROM + 8 * HOUR, zone: 'UTC', gridMinutes: 30}}
          now={FROM + 2 * HOUR}
          teams={[teams[1]]}
          steps={[step({})]}
          selectedStepId={1}
          onSelect={vi.fn()}
        />
      </QueryClientProvider>,
    );

    // Axis 24 px + one 36 px row: below the bar, not over the time axis.
    expect(screen.getByRole('dialog')).toHaveStyle({top: '60px'});
    // Three rows of room (24 + 3 × 36 + 8), so the scroller does not clip the popover.
    expect(screen.getByTestId('timeline-scroller').firstElementChild).toHaveStyle({height: '140px'});
  });
});
