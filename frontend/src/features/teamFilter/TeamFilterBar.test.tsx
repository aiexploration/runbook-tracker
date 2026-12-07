import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import type {TeamDto} from '../../shared/api/types';
import {step} from '../../test/fixtures';
import {queryKeys} from '../steps';
import {TeamFilterBar} from './TeamFilterBar';

const teams: TeamDto[] = [
  {id: 2, name: 'DB', colour: '#111111', displayOrder: 0, oncallContact: null},
  {id: 7, name: 'Unix', colour: '#222222', displayOrder: 1, oncallContact: null},
];
const steps = [step({id: 1, teamId: 2}), step({id: 2, teamId: 7}), step({id: 3, teamId: 7})];

function renderBar(selectedStepId: number | null) {
  const onChange = vi.fn();
  const onSelectionChange = vi.fn();
  const client = new QueryClient({defaultOptions: {queries: {retry: false}}});
  client.setQueryData(queryKeys.steps(1), steps);
  const ui = (value: number | null) => (
    <QueryClientProvider client={client}>
      <TeamFilterBar
        runbookId={1}
        teams={teams}
        value={value}
        onChange={onChange}
        selectedStepId={selectedStepId}
        onSelectionChange={onSelectionChange}
      />
    </QueryClientProvider>
  );
  const view = render(ui(null));
  return {onChange, onSelectionChange, rerender: (value: number | null) => view.rerender(ui(value))};
}

describe('TeamFilterBar', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify(steps), {status: 200})));
  });

  afterEach(() => vi.unstubAllGlobals());

  it('clears a selected step from another team when a team is chosen', async () => {
    const {onChange, onSelectionChange} = renderBar(1);

    await userEvent.selectOptions(screen.getByLabelText('Team'), 'Unix');

    expect(onChange).toHaveBeenCalledWith(7);
    expect(onSelectionChange).toHaveBeenCalledWith(null);
  });

  it('keeps a selected step of the chosen team', async () => {
    const {onSelectionChange} = renderBar(2);

    await userEvent.selectOptions(screen.getByLabelText('Team'), 'Unix');

    expect(onSelectionChange).not.toHaveBeenCalled();
  });

  it('counts the filtered steps against the runbook total', () => {
    const {rerender} = renderBar(null);
    rerender(7);

    expect(screen.getByTestId('team-filter-hint')).toHaveTextContent('Showing Unix: 2 of 3 steps');
  });
});
