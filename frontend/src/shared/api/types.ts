/** Types mirroring the backend's DTO records. Times are ISO-8601 strings in UTC. */

export type StepStatus =
  | 'NOT_STARTED'
  | 'STARTED'
  | 'COMPLETED'
  | 'SKIPPED'
  | 'POSTPONED'
  | 'FAILED';

export type DisplayStatus =
  | 'UPCOMING'
  | 'BLOCKED'
  | 'STARTED'
  | 'OVERDUE'
  | 'POSTPONED'
  | 'FAILED'
  | 'COMPLETED'
  | 'COMPLETED_LATE'
  | 'SKIPPED';

export type StepAction = 'START' | 'SKIP' | 'COMPLETE' | 'POSTPONE' | 'FAIL' | 'REOPEN';

export interface RunbookDto {
  id: number;
  name: string;
  description: string | null;
  windowStart: string;
  windowEnd: string;
}

export interface TeamDto {
  id: number;
  name: string;
  colour: string;
  displayOrder: number;
  oncallContact: string | null;
}

export interface StepDto {
  id: number;
  code: string;
  title: string;
  teamId: number;
  teamName: string;
  phase: string | null;
  owner: string;
  backupOwner: string | null;
  plannedStart: string;
  plannedEnd: string;
  actualStart: string | null;
  actualEnd: string | null;
  status: StepStatus;
  displayStatus: DisplayStatus;
  allowedActions: StepAction[];
  statusComment: string | null;
  dependsOn: string[];
  evidenceRequired: boolean;
  version: number;
}

export interface StepDetailDto {
  step: StepDto;
  description: string | null;
  instructions: string | null;
  rollback: string | null;
}
