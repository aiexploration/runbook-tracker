import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import {afterEach, describe, expect, it, vi} from 'vitest';
import {step} from '../../test/fixtures';
import {StepDetailPanel} from './StepDetailPanel';

function renderPanel(stepId: number | null) {
  render(
    <QueryClientProvider client={new QueryClient({defaultOptions: {queries: {retry: false}}})}>
      <StepDetailPanel runbookId={1} stepId={stepId} zone="UTC" />
    </QueryClientProvider>,
  );
}

describe('StepDetailPanel', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('invites a selection when nothing is selected', () => {
    renderPanel(null);

    expect(screen.getByText(/Select a step/)).toBeInTheDocument();
  });

  it('shows the runbook text, owners, comment and the allowed actions', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            step: step({
              code: 'S-047',
              title: 'Switch replica to primary',
              status: 'POSTPONED',
              displayStatus: 'POSTPONED',
              statusComment: 'Waiting for DBA sign-off',
              backupOwner: 'K. Osei',
              allowedActions: ['START', 'SKIP'],
            }),
            description: 'Promote the replica.',
            instructions: 'Run fo_promote.sh',
            rollback: null,
          }),
          {status: 200},
        ),
      ),
    );

    renderPanel(47);

    expect(await screen.findByRole('heading', {name: /S-047/})).toBeInTheDocument();
    expect(screen.getByText('Promote the replica.')).toBeInTheDocument();
    expect(screen.getByText('Run fo_promote.sh')).toBeInTheDocument();
    expect(screen.getByText(/backup K. Osei/)).toBeInTheDocument();
    expect(screen.getByText('“Waiting for DBA sign-off”')).toBeInTheDocument();
    expect(screen.getByText('Postponed')).toBeInTheDocument();
    expect(screen.getByRole('button', {name: 'Start'})).toBeInTheDocument();
    expect(screen.queryByText('Rollback')).not.toBeInTheDocument();
  });
});
