import {useQueryClient} from '@tanstack/react-query';
import {useEffect} from 'react';
import {queryKeys} from '../steps';

/**
 * Subscribes to the runbook's Server-Sent Events stream. A `step-changed` event refreshes the
 * steps and that step's detail; `tick` refreshes steps so overdue states appear on time.
 * EventSource reconnects by itself if the connection drops.
 */
export function useLiveUpdates(runbookId: number | null): void {
  const client = useQueryClient();
  useEffect(() => {
    if (runbookId === null || typeof EventSource === 'undefined') {
      return undefined;
    }
    const source = new EventSource(`/api/v1/runbooks/${runbookId}/stream`);
    const refreshSteps = (): void => {
      void client.invalidateQueries({queryKey: queryKeys.steps(runbookId)});
    };
    source.addEventListener('step-changed', (event) => {
      refreshSteps();
      const {stepId} = JSON.parse((event as MessageEvent<string>).data) as {stepId: number};
      void client.invalidateQueries({queryKey: queryKeys.step(stepId)});
    });
    source.addEventListener('tick', refreshSteps);
    return () => source.close();
  }, [client, runbookId]);
}
