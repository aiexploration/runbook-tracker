import type {DisplayStatus} from '../../shared/api/types';

/** How a bar looks for each display status. Colours come from CSS variables set by the theme. */
export type BarLook = 'upcoming' | 'started' | 'done' | 'doneLate' | 'alert' | 'failed' | 'skipped';

const LOOKS: Record<DisplayStatus, BarLook> = {
  UPCOMING: 'upcoming',
  BLOCKED: 'upcoming',
  STARTED: 'started',
  OVERDUE: 'alert',
  POSTPONED: 'alert',
  FAILED: 'failed',
  COMPLETED: 'done',
  COMPLETED_LATE: 'doneLate',
  SKIPPED: 'skipped',
};

export function barLook(status: DisplayStatus): BarLook {
  return LOOKS[status];
}
