import {describe, expect, it} from 'vitest';
import {HOUR, MINUTE} from '../../shared/time/zones';
import {step} from '../../test/fixtures';
import {partition} from './partition';

const NOW = Date.parse('2026-12-04T12:00:00Z');
const at = (code: string, startHours: number, lengthMinutes = 30) =>
  step({
    code,
    plannedStart: new Date(NOW + startHours * HOUR).toISOString(),
    plannedEnd: new Date(NOW + startHours * HOUR + lengthMinutes * MINUTE).toISOString(),
  });

describe('partition', () => {
  it('puts steps touching the last 2 hours or the next 2 hours around now, in start order', () => {
    const parts = partition([at('C', 1.5), at('A', -2.4, 30), at('OLD', -3), at('B', 0), at('LATER', 2.5)], NOW, 0);

    expect(parts.aroundNow.map((s) => s.code)).toEqual(['A', 'B', 'C']);
    expect(parts.page.map((s) => s.code)).toEqual(['OLD', 'LATER']);
  });

  it('includes a long step that started earlier and is still running', () => {
    const parts = partition([at('LONG', -5, 5 * 60)], NOW, 0);

    expect(parts.aroundNow.map((s) => s.code)).toEqual(['LONG']);
  });

  it('pages the rest and clamps the page index', () => {
    const many = Array.from({length: 20}, (_, i) => at(`S-${String(i).padStart(2, '0')}`, 3 + i));

    const last = partition(many, NOW, 99, 8);

    expect(last.pageCount).toBe(3);
    expect(last.pageIndex).toBe(2);
    expect(last.page).toHaveLength(4);
    expect(partition(many, NOW, -1, 8).pageIndex).toBe(0);
  });

  it('has one empty page when everything is around now', () => {
    const parts = partition([at('A', 0)], NOW, 0);

    expect(parts.pageCount).toBe(1);
    expect(parts.page).toEqual([]);
  });
});
