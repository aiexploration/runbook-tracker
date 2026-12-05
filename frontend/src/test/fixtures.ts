import type {StepDto} from '../shared/api/types';

/** A step DTO for tests; override only what the test is about. */
export function step(overrides: Partial<StepDto> = {}): StepDto {
  return {
    id: 1,
    code: 'S-001',
    title: 'Stop writes',
    teamId: 2,
    teamName: 'DB',
    phase: null,
    owner: 'R. Patel',
    backupOwner: null,
    plannedStart: '2026-12-04T09:00:00Z',
    plannedEnd: '2026-12-04T10:00:00Z',
    actualStart: null,
    actualEnd: null,
    status: 'NOT_STARTED',
    displayStatus: 'UPCOMING',
    allowedActions: ['SKIP', 'START'],
    statusComment: null,
    dependsOn: [],
    evidenceRequired: false,
    version: 0,
    ...overrides,
  };
}

