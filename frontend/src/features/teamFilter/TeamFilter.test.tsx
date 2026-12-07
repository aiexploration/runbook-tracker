import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {describe, expect, it, vi} from 'vitest';
import type {TeamDto} from '../../shared/api/types';
import {TeamFilter} from './TeamFilter';

const teams: TeamDto[] = [
  {id: 1, name: 'Infra', colour: '#111111', displayOrder: 0, oncallContact: null},
  {id: 5, name: 'Unix', colour: '#222222', displayOrder: 1, oncallContact: null},
];

describe('TeamFilter', () => {
  it('offers all teams first, then each team in order', () => {
    render(<TeamFilter teams={teams} value={null} onChange={vi.fn()} />);

    const options = screen.getAllByRole('option').map((o) => o.textContent);
    expect(options).toEqual(['All teams', 'Infra', 'Unix']);
    expect(screen.queryByTestId('team-filter-hint')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', {name: 'Show all'})).not.toBeInTheDocument();
  });

  it('reports the chosen team id, and null for all teams', async () => {
    const onChange = vi.fn();
    const {rerender} = render(<TeamFilter teams={teams} value={null} onChange={onChange} />);

    await userEvent.selectOptions(screen.getByLabelText('Team'), 'Unix');
    expect(onChange).toHaveBeenLastCalledWith(5);

    rerender(<TeamFilter teams={teams} value={5} onChange={onChange} />);
    await userEvent.selectOptions(screen.getByLabelText('Team'), 'All teams');
    expect(onChange).toHaveBeenLastCalledWith(null);
  });

  it('shows what is filtered and clears it with Show all', async () => {
    const onChange = vi.fn();
    render(<TeamFilter teams={teams} value={5} onChange={onChange} counts={{shown: 5, total: 28}} />);

    expect(screen.getByTestId('team-filter-hint')).toHaveTextContent(/^Showing Unix: 5 of 28 steps$/);
    await userEvent.click(screen.getByRole('button', {name: 'Show all'}));
    expect(onChange).toHaveBeenCalledWith(null);
  });
});
