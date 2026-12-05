import styles from './Timeline.module.css';

const swatch = (background: string, opacity = 1): JSX.Element => (
  <span
    aria-hidden="true"
    style={{display: 'inline-block', width: 10, height: 10, borderRadius: 2, marginRight: 4, background, opacity, verticalAlign: -1}}
  />
);

/** Explains every colour on the timeline. */
export function Legend({gridMinutes}: {gridMinutes: number}): JSX.Element {
  return (
    <div className={styles.legend} aria-label="Legend">
      <span>{swatch('color-mix(in srgb, #85B7EB 45%, var(--bg))')}Upcoming (pastel team colour)</span>
      <span>
        {swatch('var(--status-started-fill)')}
        <b style={{color: 'var(--status-started-text)'}}>Started</b> (blinks)
      </span>
      <span>{swatch('var(--status-completed-fill)', 0.6)}Completed</span>
      <span>{swatch('var(--status-completed-late-fill)', 0.6)}Completed late</span>
      <span>{swatch('var(--status-overdue-fill)')}Overdue or postponed</span>
      <span>{swatch('var(--status-failed-fill)')}Failed</span>
      <span>{swatch('var(--status-skipped-fill)', 0.6)}Skipped</span>
      <span>
        <span aria-hidden="true" style={{borderLeft: '2px dotted var(--now-line)', marginRight: 4}} />
        Now
      </span>
      <span>Grid {gridMinutes === 60 ? '1 hour' : `${gridMinutes} min`}</span>
    </div>
  );
}
