import {useCallback, useState} from 'react';
import type {TeamDto} from '../../shared/api/types';
import type {TeamSelection} from './filter';

const STORAGE_KEY = 'rbt.teamFilter';

function readStored(): TeamSelection {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    const id = raw === null ? NaN : Number(raw);
    return Number.isInteger(id) && id > 0 ? id : null;
  } catch {
    return null;
  }
}

function writeStored(teamId: TeamSelection): void {
  try {
    if (teamId === null) {
      localStorage.removeItem(STORAGE_KEY);
    } else {
      localStorage.setItem(STORAGE_KEY, String(teamId));
    }
  } catch {
    // Storage unavailable (private mode, sandboxed frame): the filter still works for this visit.
  }
}

/**
 * The team filter, remembered in this browser. The remembered team applies only once the team
 * list has loaded and still contains it, so the page never shows filtered data without the
 * dropdown and hint saying so.
 */
export function useTeamFilter(teams: readonly TeamDto[] | undefined): [TeamSelection, (teamId: TeamSelection) => void] {
  const [stored, setStored] = useState<TeamSelection>(readStored);
  const setTeam = useCallback((teamId: TeamSelection) => {
    writeStored(teamId);
    setStored(teamId);
  }, []);
  const known = stored !== null && teams !== undefined && teams.some((t) => t.id === stored);
  return [known ? stored : null, setTeam];
}
