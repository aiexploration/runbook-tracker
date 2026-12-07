import type {TeamDto} from '../../shared/api/types';
import type {TeamSelection} from './filter';
import styles from './TeamFilter.module.css';

interface Props {
  teams: readonly TeamDto[];
  value: TeamSelection;
  onChange: (teamId: TeamSelection) => void;
  /** Steps shown and in total, for the "Showing Unix: 5 of 28 steps" hint. */
  counts?: {shown: number; total: number};
}

/** Header dropdown that narrows the timeline and checklist to one team. */
export function TeamFilter({teams, value, onChange, counts}: Props): JSX.Element {
  const selected = teams.find((t) => t.id === value);
  return (
    <div className={styles.filter}>
      <label>
        Team{' '}
        <select
          aria-label="Team"
          value={value ?? ''}
          onChange={(e) => onChange(e.target.value === '' ? null : Number(e.target.value))}
        >
          <option value="">All teams</option>
          {teams.map((t) => (
            <option key={t.id} value={t.id}>
              {t.name}
            </option>
          ))}
        </select>
      </label>
      {selected && (
        <>
          <span className={styles.hint} data-testid="team-filter-hint">
            <span className={styles.swatch} style={{background: selected.colour}} aria-hidden="true" />
            Showing {selected.name}
            {counts && `: ${counts.shown} of ${counts.total} steps`}
          </span>
          <button type="button" className={styles.clear} onClick={() => onChange(null)}>
            Show all
          </button>
        </>
      )}
    </div>
  );
}
