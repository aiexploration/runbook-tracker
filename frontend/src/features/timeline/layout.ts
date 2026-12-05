import {formatDay, formatTime, HOUR, MINUTE, zoneOffset, type ZoneKey} from '../../shared/time/zones';

/** The visible window and grid settings of the timeline. */
export interface TimelineWindow {
  from: number;
  to: number;
  zone: ZoneKey;
  gridMinutes: GridMinutes;
}

export type GridMinutes = 15 | 30 | 60;
export const GRID_OPTIONS: GridMinutes[] = [15, 30, 60];

/** The window that fits the panel without scrolling. Longer windows scroll sideways. */
export const BASE_SPAN = 8 * HOUR;

/** Default window: 8 hours starting 3 hours before now, on a half-hour boundary. */
export function defaultWindow(now: number, zone: ZoneKey = 'UTC'): TimelineWindow {
  const from = Math.floor(now / (30 * MINUTE)) * 30 * MINUTE - 3 * HOUR;
  return {from, to: from + BASE_SPAN, zone, gridMinutes: 30};
}

/** Width of the scrolling content as a percentage of the panel (100% for 8 h or less). */
export function contentWidthPercent(win: TimelineWindow): number {
  return Math.max(1, (win.to - win.from) / BASE_SPAN) * 100;
}

/** Horizontal position of an instant, as a percentage of the content width. */
export function xPercent(win: TimelineWindow, t: number): number {
  return ((t - win.from) / (win.to - win.from)) * 100;
}

/** Left and width of a bar, clipped to the window, as percentages. Null if not visible. */
export function barGeometry(
  win: TimelineWindow,
  start: number,
  end: number,
): {left: number; width: number} | null {
  if (end <= win.from || start >= win.to) {
    return null;
  }
  const left = xPercent(win, Math.max(start, win.from));
  const right = xPercent(win, Math.min(end, win.to));
  return {left, width: right - left};
}

export interface GridLine {
  t: number;
  left: number;
  major: boolean;
  label: string | null;
}

/**
 * Grid lines every `gridMinutes`, aligned to the zone's local clock. Major lines (with labels)
 * fall on the hour, every 2 h or every 6 h depending on how long the window is.
 */
export function gridLines(win: TimelineWindow): GridLine[] {
  const span = win.to - win.from;
  const step = win.gridMinutes * MINUTE;
  const labelEvery = span <= 12 * HOUR ? HOUR : span <= 24 * HOUR ? 2 * HOUR : 6 * HOUR;
  const lines: GridLine[] = [];
  const firstLocal = Math.ceil((win.from + zoneOffset(win.zone, win.from)) / step) * step;
  for (let local = firstLocal; ; local += step) {
    const t = local - zoneOffset(win.zone, local);
    if (t > win.to) {
      break;
    }
    const major = (t + zoneOffset(win.zone, t)) % labelEvery === 0;
    const time = formatTime(win.zone, t);
    lines.push({
      t,
      left: xPercent(win, t),
      major,
      label: major ? (span > 24 * HOUR && time === '00:00' ? formatDay(win.zone, t) : time) : null,
    });
  }
  return lines;
}
