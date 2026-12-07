import type {StepDto, TeamDto} from '../../shared/api/types';

/** The selected team's id, or null for all teams. */
export type TeamSelection = number | null;

/**
 * Items owned by the selected team. With no team selected the input array itself is returned, so
 * memoised consumers keep a stable reference.
 */
export function filterByTeam<T extends {teamId: number}>(items: T[], teamId: TeamSelection): T[] {
  return teamId === null ? items : items.filter((i) => i.teamId === teamId);
}

/** The teams to draw as timeline rows: just the selected one, or the input array for all teams. */
export function teamsToShow(teams: TeamDto[], teamId: TeamSelection): TeamDto[] {
  return teamId === null ? teams : teams.filter((t) => t.id === teamId);
}

/**
 * The step to keep selected after the team filter changes: the current selection, unless it is
 * a loaded step that belongs to a different team than the one now shown.
 */
export function selectionAfterTeamChange(
  steps: readonly StepDto[],
  selectedStepId: number | null,
  next: TeamSelection,
): number | null {
  if (selectedStepId === null || next === null) {
    return selectedStepId;
  }
  const selected = steps.find((s) => s.id === selectedStepId);
  return selected !== undefined && selected.teamId !== next ? null : selectedStepId;
}
