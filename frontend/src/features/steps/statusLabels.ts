import type {DisplayStatus} from '../../shared/api/types';

/** Human label for a display status. */
export const STATUS_LABELS: Record<DisplayStatus, string> = {
  UPCOMING: 'Not started',
  BLOCKED: 'Blocked',
  STARTED: 'Started',
  OVERDUE: 'Overdue',
  POSTPONED: 'Postponed',
  FAILED: 'Failed',
  COMPLETED: 'Completed',
  COMPLETED_LATE: 'Completed late',
  SKIPPED: 'Skipped',
};
