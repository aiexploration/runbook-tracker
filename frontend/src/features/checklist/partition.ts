import type {StepDto} from '../../shared/api/types';
import {HOUR} from '../../shared/time/zones';

/** How far either side of now the "around now" list reaches. */
export const AROUND_NOW = 2 * HOUR;
export const PAGE_SIZE = 8;

export interface ChecklistParts {
  /** Steps planned within the last 2 hours and the next 2 hours, by planned start. */
  aroundNow: StepDto[];
  /** Every other step, by planned start, for the requested page. */
  page: StepDto[];
  pageIndex: number;
  pageCount: number;
  otherCount: number;
}

/** Splits steps into "around now" and a paged list of the rest. Page index is clamped. */
export function partition(steps: StepDto[], now: number, pageIndex: number, pageSize = PAGE_SIZE): ChecklistParts {
  const byStart = [...steps].sort(
    (a, b) => Date.parse(a.plannedStart) - Date.parse(b.plannedStart) || a.code.localeCompare(b.code),
  );
  const isAroundNow = (s: StepDto): boolean =>
    Date.parse(s.plannedEnd) >= now - AROUND_NOW && Date.parse(s.plannedStart) <= now + AROUND_NOW;
  const aroundNow = byStart.filter(isAroundNow);
  const others = byStart.filter((s) => !isAroundNow(s));
  const pageCount = Math.max(1, Math.ceil(others.length / pageSize));
  const index = Math.min(Math.max(0, pageIndex), pageCount - 1);
  return {
    aroundNow,
    page: others.slice(index * pageSize, index * pageSize + pageSize),
    pageIndex: index,
    pageCount,
    otherCount: others.length,
  };
}
