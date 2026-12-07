import {useState} from 'react';
import type {StepDto} from '../../shared/api/types';
import {useNow} from '../../shared/time/useNow';
import {formatDay, formatTime, type ZoneKey} from '../../shared/time/zones';
import {ActionButtons, STATUS_LABELS, useAllSteps} from '../steps';
import {filterByTeam, type TeamSelection} from '../teamFilter';
import styles from './Checklist.module.css';
import {partition} from './partition';

interface Props {
  runbookId: number;
  zone: ZoneKey;
  selectedStepId: number | null;
  onSelect: (stepId: number) => void;
  /** Show only this team's steps; null shows every team. */
  teamId?: TeamSelection;
}

const ALERT = new Set(['OVERDUE', 'POSTPONED', 'FAILED', 'COMPLETED_LATE']);

/**
 * Checklist under the timeline: steps from the last 2 h to the next 2 h, then every other step
 * a page at a time. Each row has the same actions as the timeline.
 */
export function Checklist({runbookId, zone, selectedStepId, onSelect, teamId = null}: Props): JSX.Element {
  const now = useNow();
  const steps = useAllSteps(runbookId);
  const [pageIndex, setPageIndex] = useState(0);
  const [pagedTeam, setPagedTeam] = useState<TeamSelection>(teamId);
  if (pagedTeam !== teamId) {
    // A different team has a different number of pages: start again from the first.
    setPagedTeam(teamId);
    setPageIndex(0);
  }

  if (steps.isError) {
    return <p role="alert">Could not load the checklist.</p>;
  }
  const parts = partition(filterByTeam(steps.data ?? [], teamId), now, pageIndex);

  const table = (rows: StepDto[], caption: string, empty: string): JSX.Element => (
    <table className={styles.table}>
      <caption className={styles.caption}>{caption}</caption>
      <thead>
        <tr>
          <th scope="col">Planned</th>
          <th scope="col">Step</th>
          <th scope="col">Team</th>
          <th scope="col">Owner</th>
          <th scope="col">Status</th>
          <th scope="col">Actions</th>
        </tr>
      </thead>
      <tbody>
        {rows.length === 0 && (
          <tr>
            <td colSpan={6} className={styles.empty}>
              {empty}
            </td>
          </tr>
        )}
        {rows.map((s) => (
          <tr key={s.id} className={s.id === selectedStepId ? styles.selected : undefined}>
            <td>
              {formatDay(zone, Date.parse(s.plannedStart))} {formatTime(zone, Date.parse(s.plannedStart))}–
              {formatTime(zone, Date.parse(s.plannedEnd))}
            </td>
            <td>
              <button type="button" className={styles.link} onClick={() => onSelect(s.id)}>
                {s.code}
              </button>{' '}
              {s.title}
            </td>
            <td>{s.teamName}</td>
            <td>{s.owner}</td>
            <td className={ALERT.has(s.displayStatus) ? styles.alert : undefined}>
              {STATUS_LABELS[s.displayStatus]}
              {s.statusComment && <span className={styles.comment}> — {s.statusComment}</span>}
            </td>
            <td>
              <ActionButtons runbookId={runbookId} step={s} compact />
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );

  return (
    <section aria-label="Checklist" className={styles.checklist}>
      {table(parts.aroundNow, 'Checklist: last 2 hours and next 2 hours', 'Nothing planned around now.')}
      {table(parts.page, `All other steps (${parts.otherCount})`, 'No other steps.')}
      <nav className={styles.pager} aria-label="Checklist pages">
        <button type="button" disabled={parts.pageIndex === 0} onClick={() => setPageIndex(parts.pageIndex - 1)}>
          Previous
        </button>
        <span>
          Page {parts.pageIndex + 1} of {parts.pageCount}
        </span>
        <button
          type="button"
          disabled={parts.pageIndex >= parts.pageCount - 1}
          onClick={() => setPageIndex(parts.pageIndex + 1)}
        >
          Next
        </button>
      </nav>
    </section>
  );
}
