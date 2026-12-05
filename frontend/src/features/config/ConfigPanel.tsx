import type {StyledStatus} from '../../shared/theme/theme';
import {useTheme} from '../../shared/theme/ThemeProvider';
import {STATUS_LABELS, useTeams} from '../steps';
import {useResetStatusStyles, useResetTeamColours, useSaveStatusStyle, useSaveTeamColour} from './api';
import styles from './Config.module.css';

const STATUSES: StyledStatus[] = ['STARTED', 'COMPLETED', 'COMPLETED_LATE', 'OVERDUE', 'POSTPONED', 'FAILED', 'SKIPPED'];

/**
 * Colour settings: each team's colour (used for its row and upcoming bars) and each status's fill
 * and text colour for the current skin. Changes save straight away; reset returns to defaults.
 */
export function ConfigPanel(): JSX.Element {
  const {skin, statusStyles} = useTheme();
  const teams = useTeams();
  const saveTeam = useSaveTeamColour();
  const resetTeams = useResetTeamColours();
  const saveStyle = useSaveStatusStyle(skin);
  const resetStyles = useResetStatusStyles(skin);
  const error = saveTeam.error ?? resetTeams.error ?? saveStyle.error ?? resetStyles.error;

  return (
    <section className={styles.panel} aria-label="Colour settings">
      <h2 className={styles.heading}>Team colours</h2>
      <div className={styles.grid}>
        {(teams.data ?? []).map((t) => (
          <label key={t.id} className={styles.item}>
            <input
              type="color"
              aria-label={`${t.name} colour`}
              defaultValue={t.colour.toLowerCase()}
              onBlur={(e) => {
                if (e.target.value.toUpperCase() !== t.colour) {
                  saveTeam.mutate({teamId: t.id, colour: e.target.value});
                }
              }}
            />
            {t.name}
          </label>
        ))}
      </div>
      <button type="button" onClick={() => resetTeams.mutate()}>
        Reset team colours
      </button>

      <h2 className={styles.heading}>Status colours ({skin} skin)</h2>
      <div className={styles.grid}>
        {STATUSES.map((status) => (
          <div key={status} className={styles.item}>
            <span className={styles.sample} style={{background: statusStyles[status].fill, color: statusStyles[status].text}}>
              {STATUS_LABELS[status]}
            </span>
            <label>
              Fill{' '}
              <input
                type="color"
                aria-label={`${STATUS_LABELS[status]} fill`}
                value={statusStyles[status].fill.toLowerCase()}
                onChange={(e) => saveStyle.mutate({status, fill: e.target.value, text: statusStyles[status].text})}
              />
            </label>
            <label>
              Text{' '}
              <input
                type="color"
                aria-label={`${STATUS_LABELS[status]} text`}
                value={statusStyles[status].text.toLowerCase()}
                onChange={(e) => saveStyle.mutate({status, fill: statusStyles[status].fill, text: e.target.value})}
              />
            </label>
          </div>
        ))}
      </div>
      <button type="button" onClick={() => resetStyles.mutate()}>
        Reset {skin} status colours
      </button>
      {error && (
        <p role="alert" className={styles.error}>
          {error.message}
        </p>
      )}
    </section>
  );
}
