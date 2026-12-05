import type {StepDto} from '../../shared/api/types';
import {STATUS_LABELS} from '../steps';
import {barLook} from './statusClass';
import styles from './Timeline.module.css';

interface Props {
  step: StepDto;
  left: number;
  width: number;
  top: number;
  teamColour: string;
  selected: boolean;
  onSelect: (stepId: number) => void;
}

/** One step on the timeline. Its look comes from the display status; colours from the theme. */
export function StepBar({step, left, width, top, teamColour, selected, onSelect}: Props): JSX.Element {
  const look = barLook(step.displayStatus);
  const label = STATUS_LABELS[step.displayStatus];
  const mark = look === 'done' || look === 'doneLate' ? '✓ ' : look === 'failed' ? '✕ ' : '';
  return (
    <button
      type="button"
      className={`${styles.bar} ${styles[look]} ${selected ? styles.selected : ''}`}
      style={{
        left: `${left}%`,
        width: `calc(${width}% - 3px)`,
        top,
        ['--team' as string]: teamColour,
      }}
      title={`${step.code} ${step.title}: ${label}`}
      aria-label={`${step.code} ${step.title}, ${label}`}
      aria-pressed={selected}
      data-status={step.displayStatus}
      onClick={() => onSelect(step.id)}
    >
      {mark}
      {step.code} {step.title}
    </button>
  );
}
