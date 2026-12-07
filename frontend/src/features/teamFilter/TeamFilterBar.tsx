import type {TeamDto} from '../../shared/api/types';
import {useAllSteps} from '../steps';
import {filterByTeam, selectionAfterTeamChange, type TeamSelection} from './filter';
import {TeamFilter} from './TeamFilter';

interface Props {
  runbookId: number;
  teams: readonly TeamDto[];
  value: TeamSelection;
  onChange: (teamId: TeamSelection) => void;
  selectedStepId: number | null;
  /** Called with the step to keep selected after a team change (null clears it). */
  onSelectionChange: (stepId: number | null) => void;
}

/**
 * The team filter with its step counts. It reads the runbook's steps itself (sharing the
 * checklist's query), so live updates re-render only this bar, not the whole app shell.
 */
export function TeamFilterBar({runbookId, teams, value, onChange, selectedStepId, onSelectionChange}: Props): JSX.Element {
  const steps = useAllSteps(runbookId);
  const list = steps.data;

  const change = (next: TeamSelection): void => {
    onChange(next);
    const keep = selectionAfterTeamChange(list ?? [], selectedStepId, next);
    if (keep !== selectedStepId) {
      onSelectionChange(keep);
    }
  };

  return (
    <TeamFilter
      teams={teams}
      value={value}
      onChange={change}
      counts={list ? {shown: filterByTeam(list, value).length, total: list.length} : undefined}
    />
  );
}
