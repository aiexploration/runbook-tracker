import {describe, expect, it} from 'vitest';
import type {TeamDto} from '../../shared/api/types';
import {step} from '../../test/fixtures';
import {filterByTeam, teamsToShow} from './filter';

const teams: TeamDto[] = [
  {id: 1, name: 'Infra', colour: '#111111', displayOrder: 0, oncallContact: null},
  {id: 5, name: 'Unix', colour: '#222222', displayOrder: 1, oncallContact: null},
];
const steps = [step({id: 1, teamId: 1}), step({id: 2, teamId: 5}), step({id: 3, teamId: 5})];

describe('filterByTeam', () => {
  it('keeps only the selected team', () => {
    expect(filterByTeam(steps, 5).map((s) => s.id)).toEqual([2, 3]);
  });

  it('keeps everything for all teams, as a copy', () => {
    const all = filterByTeam(steps, null);
    expect(all).toEqual(steps);
    expect(all).not.toBe(steps);
  });

  it('returns nothing for a team with no steps', () => {
    expect(filterByTeam(steps, 99)).toEqual([]);
  });
});

describe('teamsToShow', () => {
  it('shows one row for the selected team and every row otherwise', () => {
    expect(teamsToShow(teams, 5).map((t) => t.name)).toEqual(['Unix']);
    expect(teamsToShow(teams, null).map((t) => t.name)).toEqual(['Infra', 'Unix']);
  });
});
