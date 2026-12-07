import {act, renderHook} from '@testing-library/react';
import {afterEach, describe, expect, it} from 'vitest';
import type {TeamDto} from '../../shared/api/types';
import {useTeamFilter} from './useTeamFilter';

const teams: TeamDto[] = [{id: 5, name: 'Unix', colour: '#222222', displayOrder: 0, oncallContact: null}];

describe('useTeamFilter', () => {
  afterEach(() => localStorage.clear());

  it('starts on all teams', () => {
    const {result} = renderHook(() => useTeamFilter(teams));
    expect(result.current[0]).toBeNull();
  });

  it('remembers the choice across reloads and forgets it on all teams', () => {
    const first = renderHook(() => useTeamFilter(teams));
    act(() => first.result.current[1](5));
    expect(first.result.current[0]).toBe(5);

    const reloaded = renderHook(() => useTeamFilter(teams));
    expect(reloaded.result.current[0]).toBe(5);

    act(() => reloaded.result.current[1](null));
    expect(localStorage.getItem('rbt.teamFilter')).toBeNull();
  });

  it('falls back to all teams when the remembered team no longer exists', () => {
    localStorage.setItem('rbt.teamFilter', '42');
    const {result} = renderHook(() => useTeamFilter(teams));
    expect(result.current[0]).toBeNull();
  });

  it('keeps the remembered team while the team list is still loading', () => {
    localStorage.setItem('rbt.teamFilter', '5');
    const {result} = renderHook(() => useTeamFilter(undefined));
    expect(result.current[0]).toBe(5);
  });

  it('ignores a corrupt stored value', () => {
    localStorage.setItem('rbt.teamFilter', 'unix');
    const {result} = renderHook(() => useTeamFilter(teams));
    expect(result.current[0]).toBeNull();
  });
});
