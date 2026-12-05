import {describe, expect, it} from 'vitest';
import {step} from '../../test/fixtures';
import {actionsFor} from './actions';

describe('actionsFor', () => {
  it('offers Start and Skip for a step that has not started', () => {
    expect(actionsFor(step({allowedActions: ['SKIP', 'START']})).map((a) => a.label)).toEqual([
      'Start',
      'Skip',
    ]);
  });

  it('offers Complete, Postpone and Failed for a started step', () => {
    const views = actionsFor(
      step({status: 'STARTED', allowedActions: ['FAIL', 'COMPLETE', 'POSTPONE']}),
    );

    expect(views.map((a) => a.label)).toEqual(['Complete', 'Postpone', 'Failed']);
    expect(views.filter((a) => a.asksForComment).map((a) => a.action)).toEqual(['POSTPONE', 'FAIL']);
  });

  it('calls Start "Retry" after a failure', () => {
    expect(actionsFor(step({status: 'FAILED', allowedActions: ['START', 'SKIP']}))[0].label).toBe(
      'Retry',
    );
  });

  it('shows nothing the backend did not allow', () => {
    expect(actionsFor(step({allowedActions: []}))).toEqual([]);
  });
});
