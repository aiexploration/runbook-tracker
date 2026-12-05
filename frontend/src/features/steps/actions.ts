import type {StepAction, StepDto} from '../../shared/api/types';

/**
 * Presentation of step actions. Which actions are allowed is decided by the backend's state
 * machine and arrives as `allowedActions`; this file only says how each one looks.
 */
export interface ActionView {
  action: StepAction;
  label: string;
  tone: 'go' | 'bad' | 'plain';
  /** Asks for an optional comment before it is sent. */
  asksForComment: boolean;
}

const VIEWS: Record<StepAction, Omit<ActionView, 'action'>> = {
  START: {label: 'Start', tone: 'go', asksForComment: false},
  COMPLETE: {label: 'Complete', tone: 'go', asksForComment: false},
  POSTPONE: {label: 'Postpone', tone: 'plain', asksForComment: true},
  FAIL: {label: 'Failed', tone: 'bad', asksForComment: true},
  SKIP: {label: 'Skip', tone: 'plain', asksForComment: false},
  REOPEN: {label: 'Reopen', tone: 'plain', asksForComment: false},
};

/** Display order: the main action first, then alternatives, then corrections. */
const ORDER: StepAction[] = ['START', 'COMPLETE', 'POSTPONE', 'FAIL', 'SKIP', 'REOPEN'];

/** The buttons to show for a step, in display order. "Start" reads as "Retry" after a failure. */
export function actionsFor(step: StepDto): ActionView[] {
  return ORDER.filter((a) => step.allowedActions.includes(a)).map((action) => ({
    action,
    ...VIEWS[action],
    label: action === 'START' && step.status === 'FAILED' ? 'Retry' : VIEWS[action].label,
  }));
}

/** Placeholder for the optional comment box. */
export function commentPrompt(action: StepAction): string {
  return action === 'FAIL' ? 'What failed? (optional)' : 'Why is it postponed? (optional)';
}
