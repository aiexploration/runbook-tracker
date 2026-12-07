import type {TeamDto} from '../../shared/api/types';

/** The selected team's id, or null for all teams. */
export type TeamSelection = number | null;

/** Items owned by the selected team; every item when no team is selected. */
export function filterByTeam<T extends {teamId: number}>(items: readonly T[], teamId: TeamSelection): T[] {
  return teamId === null ? [...items] : items.filter((i) => i.teamId === teamId);
}

/** The teams to draw as timeline rows: just the selected one, or all of them. */
export function teamsToShow(teams: readonly TeamDto[], teamId: TeamSelection): TeamDto[] {
  return teamId === null ? [...teams] : teams.filter((t) => t.id === teamId);
}
