import {useState} from 'react';
import {HOUR} from '../../shared/time/zones';
import {formatDay, formatTime, fromLocalInput, toLocalInput, ZONES, type ZoneKey} from '../../shared/time/zones';
import {BASE_SPAN, defaultWindow, GRID_OPTIONS, type GridMinutes, type TimelineWindow} from './layout';
import styles from './Timeline.module.css';

/** Longest window the API serves. */
const MAX_SPAN = 7 * 24 * HOUR;

interface Props {
  win: TimelineWindow;
  onChange: (win: TimelineWindow) => void;
  now: number;
  runbookWindow?: {start: number; end: number};
}

/** Date-time pickers, presets, time zone and grid size for the timeline. */
export function TimelineToolbar({win, onChange, now, runbookWindow}: Props): JSX.Element {
  const [error, setError] = useState<string | null>(null);

  const setRange = (from: number, to: number): void => {
    if (Number.isNaN(from) || Number.isNaN(to)) {
      setError('Enter a valid date and time');
      return;
    }
    if (to <= from) {
      setError('"To" must be after "From"');
      return;
    }
    if (to - from > MAX_SPAN) {
      setError('Pick a window of 7 days or less');
      return;
    }
    setError(null);
    onChange({...win, from, to});
  };

  const todayNineToFive = (): void => {
    const day = toLocalInput(win.zone, now).slice(0, 10);
    const from = fromLocalInput(win.zone, `${day}T09:00`);
    setRange(from, from + BASE_SPAN);
  };

  return (
    <div className={styles.toolbar}>
      <label>
        From{' '}
        <input
          type="datetime-local"
          aria-label="From"
          value={toLocalInput(win.zone, win.from)}
          onChange={(e) => setRange(fromLocalInput(win.zone, e.target.value), win.to)}
        />
      </label>
      <label>
        To{' '}
        <input
          type="datetime-local"
          aria-label="To"
          value={toLocalInput(win.zone, win.to)}
          onChange={(e) => setRange(win.from, fromLocalInput(win.zone, e.target.value))}
        />
      </label>
      <button type="button" onClick={() => onChange({...defaultWindow(now, win.zone), gridMinutes: win.gridMinutes})}>
        8 h around now
      </button>
      <button type="button" onClick={todayNineToFive}>
        Today 09:00–17:00
      </button>
      {runbookWindow && (
        <button type="button" onClick={() => setRange(runbookWindow.start, runbookWindow.end)}>
          Whole runbook
        </button>
      )}
      <label>
        Timezone{' '}
        <select
          aria-label="Timezone"
          value={win.zone}
          onChange={(e) => onChange({...win, zone: e.target.value as ZoneKey})}
        >
          {(Object.keys(ZONES) as ZoneKey[]).map((z) => (
            <option key={z} value={z}>
              {ZONES[z].label}
            </option>
          ))}
        </select>
      </label>
      <label>
        Grid{' '}
        <select
          aria-label="Grid"
          value={win.gridMinutes}
          onChange={(e) => onChange({...win, gridMinutes: Number(e.target.value) as GridMinutes})}
        >
          {GRID_OPTIONS.map((g) => (
            <option key={g} value={g}>
              {g === 60 ? '1 hour' : `${g} min`}
            </option>
          ))}
        </select>
      </label>
      <span className={styles.clock} aria-live="polite">
        Now {formatDay(win.zone, now)} {formatTime(win.zone, now)} {ZONES[win.zone].label}
      </span>
      {error && (
        <span role="alert" className={styles.error}>
          {error}
        </span>
      )}
    </div>
  );
}
