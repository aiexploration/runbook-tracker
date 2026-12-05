import type {StepDto} from '../../shared/api/types';
import {formatDay, formatTime, ZONES, type ZoneKey} from '../../shared/time/zones';
import {EvidenceSection} from '../evidence';
import {ActionButtons, STATUS_LABELS, useStepDetail} from '../steps';
import styles from './StepDetail.module.css';

interface Props {
  runbookId: number;
  stepId: number | null;
  zone: ZoneKey;
}

/** The selected step: runbook text, owners, times, last comment and the same actions. */
export function StepDetailPanel({runbookId, stepId, zone}: Props): JSX.Element {
  const detail = useStepDetail(stepId);

  if (stepId === null) {
    return <section className={styles.panel}>Select a step on the timeline or in the checklist.</section>;
  }
  if (detail.isPending) {
    return <section className={styles.panel}>Loading…</section>;
  }
  if (detail.isError) {
    return (
      <section className={styles.panel} role="alert">
        Could not load this step.
      </section>
    );
  }
  const {step, description, instructions, rollback} = detail.data;
  const alert = ['OVERDUE', 'POSTPONED', 'FAILED', 'COMPLETED_LATE'].includes(step.displayStatus);

  return (
    <section className={styles.panel} aria-label={`Step ${step.code}`}>
      <div className={styles.head}>
        <div>
          <h2 className={styles.title}>
            {step.code} · {step.title}
          </h2>
          <div className={styles.meta}>
            {step.teamName} · Owner {step.owner}
            {step.backupOwner && ` (backup ${step.backupOwner})`} · Planned {when(zone, step)}
            {step.actualStart && ` · Started ${formatTime(zone, Date.parse(step.actualStart))}`}
            {step.actualEnd && ` · Completed ${formatTime(zone, Date.parse(step.actualEnd))}`}
          </div>
          {step.dependsOn.length > 0 && <div className={styles.meta}>Depends on {step.dependsOn.join(', ')}</div>}
        </div>
        <span className={alert ? styles.statusAlert : styles.status}>{STATUS_LABELS[step.displayStatus]}</span>
      </div>
      {step.statusComment && <p className={styles.comment}>“{step.statusComment}”</p>}
      <div className={styles.runbookText}>
        <span className={styles.source}>From the runbook</span>
        <p>{description ?? 'No description in the runbook.'}</p>
        {instructions && (
          <>
            <h3>Instructions</h3>
            <p>{instructions}</p>
          </>
        )}
        {rollback && (
          <>
            <h3>Rollback</h3>
            <p>{rollback}</p>
          </>
        )}
      </div>
      <ActionButtons runbookId={runbookId} step={step} />
      <EvidenceSection stepId={step.id} zone={zone} required={step.evidenceRequired} />
    </section>
  );
}

function when(zone: ZoneKey, step: StepDto): string {
  const start = Date.parse(step.plannedStart);
  return `${formatDay(zone, start)} ${formatTime(zone, start)}–${formatTime(zone, Date.parse(step.plannedEnd))} ${ZONES[zone].label}`;
}
