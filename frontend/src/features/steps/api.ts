import {useQuery, type UseQueryResult} from '@tanstack/react-query';
import {http} from '../../shared/api/http';
import type {RunbookDto, StepDto, TeamDto} from '../../shared/api/types';

/** Query keys in one place so invalidation can't drift from the queries. */
export const queryKeys = {
  runbooks: ['runbooks'] as const,
  teams: ['teams'] as const,
  steps: (runbookId: number) => ['steps', runbookId] as const,
  stepsInWindow: (runbookId: number, from: number, to: number) =>
    ['steps', runbookId, from, to] as const,
  step: (stepId: number) => ['step', stepId] as const,
};

export function useRunbooks(): UseQueryResult<RunbookDto[]> {
  return useQuery({queryKey: queryKeys.runbooks, queryFn: () => http<RunbookDto[]>('/v1/runbooks')});
}

export function useTeams(): UseQueryResult<TeamDto[]> {
  return useQuery({queryKey: queryKeys.teams, queryFn: () => http<TeamDto[]>('/v1/teams')});
}

/** Steps overlapping [from, to). The backend caps the window at 7 days. */
export function useStepsInWindow(
  runbookId: number,
  from: number,
  to: number,
): UseQueryResult<StepDto[]> {
  return useQuery({
    queryKey: queryKeys.stepsInWindow(runbookId, from, to),
    queryFn: () => {
      const params = new URLSearchParams({
        from: new Date(from).toISOString(),
        to: new Date(to).toISOString(),
      });
      return http<StepDto[]>(`/v1/runbooks/${runbookId}/steps?${params.toString()}`);
    },
    placeholderData: (previous) => previous,
  });
}

/** Every step in the runbook (for the checklist, which pages through all of them). */
export function useAllSteps(runbookId: number, enabled = true): UseQueryResult<StepDto[]> {
  return useQuery({
    queryKey: queryKeys.steps(runbookId),
    enabled,
    queryFn: () => http<StepDto[]>(`/v1/runbooks/${runbookId}/steps`),
  });
}
