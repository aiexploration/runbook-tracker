import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {describe, expect, it, vi} from 'vitest';
import {step} from '../../test/fixtures';
import {ActionPopover} from './ActionPopover';

function renderPopover(onClose = vi.fn()) {
  render(
    <QueryClientProvider client={new QueryClient()}>
      <ActionPopover
        runbookId={1}
        step={step({status: 'STARTED', displayStatus: 'STARTED', allowedActions: ['COMPLETE', 'POSTPONE', 'FAIL']})}
        left={20}
        top={60}
        onClose={onClose}
      />
    </QueryClientProvider>,
  );
  return onClose;
}

describe('ActionPopover', () => {
  it('shows the actions allowed for the step on the bar', () => {
    renderPopover();

    const dialog = screen.getByRole('dialog', {name: 'Actions for S-001'});
    expect(dialog).toHaveTextContent('S-001 · Started');
    expect(screen.getByRole('button', {name: 'Complete'})).toBeInTheDocument();
    expect(screen.getByRole('button', {name: 'Postpone'})).toBeInTheDocument();
    expect(screen.getByRole('button', {name: 'Failed'})).toBeInTheDocument();
  });

  it('closes on Escape and on the close button', async () => {
    const onClose = renderPopover();

    await userEvent.keyboard('{Escape}');
    await userEvent.click(screen.getByRole('button', {name: 'Close'}));

    expect(onClose).toHaveBeenCalledTimes(2);
  });
});
