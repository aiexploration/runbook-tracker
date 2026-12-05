import {describe, expect, it} from 'vitest';
import {
  formatDay,
  formatTime,
  fromLocalInput,
  HOUR,
  MINUTE,
  startOfLocalDay,
  toLocalInput,
  zoneOffset,
} from './zones';

const T = Date.parse('2026-12-04T09:30:00Z');

describe('zones', () => {
  it('knows the offsets of the supported zones', () => {
    expect(zoneOffset('UTC', T)).toBe(0);
    expect(zoneOffset('IST', T)).toBe(5 * HOUR + 30 * MINUTE);
    expect(zoneOffset('EST', T)).toBe(-5 * HOUR);
  });

  it('follows daylight saving in EST', () => {
    expect(zoneOffset('EST', Date.parse('2026-07-01T12:00:00Z'))).toBe(-4 * HOUR);
  });

  it('round-trips picker values in every zone', () => {
    for (const zone of ['UTC', 'EST', 'IST'] as const) {
      expect(fromLocalInput(zone, toLocalInput(zone, T))).toBe(T);
    }
  });

  it('shows the picker value in local time', () => {
    expect(toLocalInput('IST', T)).toBe('2026-12-04T15:00');
    expect(fromLocalInput('IST', '2026-12-04T15:00')).toBe(T);
  });

  it('returns NaN for an invalid picker value', () => {
    expect(fromLocalInput('UTC', 'not a date')).toBeNaN();
  });

  it('formats time and day in the zone', () => {
    expect(formatTime('EST', T)).toBe('04:30');
    expect(formatDay('UTC', T)).toBe('Fri 4 Dec');
  });

  it('finds the start of the local day', () => {
    expect(startOfLocalDay('IST', T)).toBe(Date.parse('2026-12-03T18:30:00Z'));
  });
});
