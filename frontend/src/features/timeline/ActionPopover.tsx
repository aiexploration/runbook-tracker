import {useEffect} from 'react';
import type {StepDto} from '../../shared/api/types';
import {ActionButtons, STATUS_LABELS} from '../steps';
import styles from './Timeline.module.css';

interface Props {
  runbookId: number;
  step: StepDto;
  left: number;
  top: number;
  onClose: () => void;
}

/** Actions shown on the selected bar itself. Escape closes it. */
export function ActionPopover({runbookId, step, left, top, onClose}: Props): JSX.Element {
  useEffect(() => {
    const onKey = (e: KeyboardEvent): void => {
      if (e.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div
      className={styles.popover}
      style={{left: `${Math.max(0, left)}%`, top}}
      role="dialog"
      aria-label={`Actions for ${step.code}`}
    >
      <b className={styles.popoverTitle}>
        {step.code} · {STATUS_LABELS[step.displayStatus]}
      </b>
      <ActionButtons runbookId={runbookId} step={step} onDone={onClose} compact />
      <button type="button" aria-label="Close" onClick={onClose}>
        ×
      </button>
    </div>
  );
}
