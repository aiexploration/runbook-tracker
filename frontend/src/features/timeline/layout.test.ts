import {describe, expect, it} from 'vitest';
import {HOUR, MINUTE} from '../../shared/time/zones';
import {
  barGeometry,
  contentWidthPercent,
  defaultWindow,
  gridLines,
  type TimelineWindow,
} from './layout';

const NOW = Date.parse('2026-12-04T14:47:00Z');
const win = (hours: number, extra: Partial<TimelineWindow> = {}): TimelineWindow => ({
  from: Date.parse('2026-12-04T08:00:00Z'),
  to: Date.parse('2026-12-04T08:00:00Z') + hours * HOUR,
  zone: 'UTC',
  gridMinutes: 30,
  ...extra,
});

describe('defaultWindow', () => {
  it('starts 3 h before now on a half hour and lasts 8 h with a 30 min grid', () => {
    const w = defaultWindow(NOW);

    expect(new Date(w.from).toISOString()).toBe('2026-12-04T11:30:00.000Z');
    expect(w.to - w.from).toBe(8 * HOUR);
    expect(w.gridMinutes).toBe(30);
  });
});

describe('contentWidthPercent', () => {
  it('fits 8 h or less in the panel and scrolls longer windows', () => {
    expect(contentWidthPercent(win(4))).toBe(100);
    expect(contentWidthPercent(win(8))).toBe(100);
    expect(contentWidthPercent(win(24))).toBe(300);
  });
});

describe('barGeometry', () => {
  it('places a bar proportionally', () => {
    expect(barGeometry(win(8), Date.parse('2026-12-04T10:00:00Z'), Date.parse('2026-12-04T12:00:00Z'))).toEqual({
      left: 25,
      width: 25,
    });
  });

  it('clips bars that start before the window', () => {
    const g = barGeometry(win(8), Date.parse('2026-12-04T07:00:00Z'), Date.parse('2026-12-04T09:00:00Z'));

    expect(g).toEqual({left: 0, width: 12.5});
  });

  it('hides bars outside the window', () => {
    expect(barGeometry(win(8), Date.parse('2026-12-04T16:00:00Z'), Date.parse('2026-12-04T17:00:00Z'))).toBeNull();
  });
});

describe('gridLines', () => {
  it('draws a line per grid step with hourly labels', () => {
    const lines = gridLines(win(2, {gridMinutes: 15}));

    expect(lines).toHaveLength(9);
    expect(lines.filter((l) => l.major).map((l) => l.label)).toEqual(['08:00', '09:00', '10:00']);
  });

  it('supports a 1 hour grid', () => {
    expect(gridLines(win(8, {gridMinutes: 60}))).toHaveLength(9);
  });

  it('aligns to the local clock in IST, where hours fall on :30 UTC', () => {
    const lines = gridLines(win(2, {zone: 'IST', gridMinutes: 60}));

    expect(lines.map((l) => l.label)).toEqual(['14:00', '15:00']);
    expect(lines[0].t - Date.parse('2026-12-04T08:00:00Z')).toBe(30 * MINUTE);
  });

  it('labels midnight with the day on multi-day windows', () => {
    const lines = gridLines(win(72, {gridMinutes: 60}));

    expect(lines.some((l) => l.label === 'Sat 5 Dec')).toBe(true);
  });
});
