import {describe, expect, it} from 'vitest';
import type {TeamDto} from '../../shared/api/types';
import {step} from '../../test/fixtures';
import {filterByTeam, selectionAfterTeamChange, teamsToShow} from './filter';

const teams: TeamDto[] = [
  {id: 1, name: 'Infra', colour: '#111111', displayOrder: 0, oncallContact: null},
  {id: 5, name: 'Unix', colour: '#222222', displayOrder: 1, oncallContact: null},
];
const steps = [step({id: 1, teamId: 1}), step({id: 2, teamId: 5}), step({id: 3, teamId: 5})];

describe('filterByTeam', () => {
  it('keeps only the selected team', () => {
    expect(filterByTeam(steps, 5).map((s) => s.id)).toEqual([2, 3]);
  });

  it('returns the same array for all teams, so memoised consumers stay stable', () => {
    expect(filterByTeam(steps, null)).toBe(steps);
  });

  it('returns nothing for a team with no steps', () => {
    expect(filterByTeam(steps, 99)).toEqual([]);
  });
});

describe('teamsToShow', () => {
  it('shows one row for the selected team and every row otherwise', () => {
    expect(teamsToShow(teams, 5).map((t) => t.name)).toEqual(['Unix']);
    expect(teamsToShow(teams, null)).toBe(teams);
  });
});

describe('selectionAfterTeamChange', () => {
  it('clears a selected step that belongs to another team', () => {
    expect(selectionAfterTeamChange(steps, 1, 5)).toBeNull();
  });

  it('keeps a selected step of the team now shown', () => {
    expect(selectionAfterTeamChange(steps, 2, 5)).toBe(2);
  });

  it('keeps the selection when switching to all teams', () => {
    expect(selectionAfterTeamChange(steps, 1, null)).toBe(1);
  });

  it('keeps a selection it cannot check because the step is not loaded', () => {
    expect(selectionAfterTeamChange([], 1, 5)).toBe(1);
  });

  it('leaves no selection as none', () => {
    expect(selectionAfterTeamChange(steps, null, 5)).toBeNull();
  });
});
