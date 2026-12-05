import {useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult} from '@tanstack/react-query';
import {ApiError, http} from '../../shared/api/http';
import type {StepAction, StepDetailDto, StepDto} from '../../shared/api/types';
import {queryKeys} from './api';

export interface ActionInput {
  step: StepDto;
  action: StepAction;
  comment?: string;
}

/** The step with its runbook text, for the detail panel. */
export function useStepDetail(stepId: number | null): UseQueryResult<StepDetailDto> {
  return useQuery({
    queryKey: queryKeys.step(stepId ?? -1),
    queryFn: () => http<StepDetailDto>(`/v1/steps/${stepId}`),
    enabled: stepId !== null,
  });
}

/**
 * Sends an action with the version the user saw. On success, or when someone else got there
 * first (STALE_UPDATE / ACTION_NOT_ALLOWED), refreshes the runbook's steps so the screen catches up.
 */
export function useStepAction(runbookId: number): UseMutationResult<StepDto, ApiError, ActionInput> {
  const client = useQueryClient();
  const refresh = (stepId: number): void => {
    void client.invalidateQueries({queryKey: queryKeys.steps(runbookId)});
    void client.invalidateQueries({queryKey: queryKeys.step(stepId)});
  };
  return useMutation<StepDto, ApiError, ActionInput>({
    mutationFn: ({step, action, comment}) =>
      http<StepDto>(`/v1/steps/${step.id}/actions`, {
        method: 'POST',
        body: JSON.stringify({action, comment: comment?.trim() || undefined, version: step.version}),
      }),
    onSuccess: (updated) => refresh(updated.id),
    onError: (error, {step}) => {
      if (error.code === 'STALE_UPDATE' || error.code === 'ACTION_NOT_ALLOWED') {
        refresh(step.id);
      }
    },
  });
}

/** A short message for an action error. */
export function actionErrorMessage(error: ApiError): string {
  switch (error.code) {
    case 'STALE_UPDATE':
      return 'Someone else changed this step. It has been refreshed; check it and try again.';
    case 'ACTION_NOT_ALLOWED':
      return 'That action is no longer allowed for this step. It has been refreshed.';
    default:
      return error.message || 'The action failed. Try again.';
  }
}
