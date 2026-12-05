import {useState} from 'react';
import type {StepAction, StepDto} from '../../shared/api/types';
import {actionsFor, commentPrompt} from './actions';
import styles from './Steps.module.css';
import {actionErrorMessage, useStepAction} from './useStepAction';

interface Props {
  runbookId: number;
  step: StepDto;
  /** Called after an action succeeds. */
  onDone?: () => void;
  compact?: boolean;
}

/**
 * The action buttons for a step, used on the timeline, in the detail panel and in the checklist.
 * Postpone and Failed first ask for an optional comment.
 */
export function ActionButtons({runbookId, step, onDone, compact = false}: Props): JSX.Element {
  const mutation = useStepAction(runbookId);
  const [asking, setAsking] = useState<StepAction | null>(null);
  const [comment, setComment] = useState('');

  const send = (action: StepAction, text?: string): void => {
    mutation.mutate(
      {step, action, comment: text},
      {
        onSuccess: () => {
          setAsking(null);
          setComment('');
          onDone?.();
        },
      },
    );
  };

  const views = actionsFor(step);
  return (
    <div className={compact ? styles.actionsCompact : styles.actions}>
      {asking ? (
        <form
          className={styles.commentForm}
          onSubmit={(e) => {
            e.preventDefault();
            send(asking, comment);
          }}
        >
          <textarea
            aria-label="Comment"
            rows={compact ? 1 : 2}
            maxLength={1000}
            placeholder={commentPrompt(asking)}
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            autoFocus
          />
          <button type="submit" className={asking === 'FAIL' ? styles.bad : undefined} disabled={mutation.isPending}>
            {asking === 'FAIL' ? 'Mark failed' : 'Postpone'}
          </button>
          <button type="button" onClick={() => setAsking(null)}>
            Cancel
          </button>
        </form>
      ) : (
        views.map((v) => (
          <button
            key={v.action}
            type="button"
            className={styles[v.tone]}
            disabled={mutation.isPending}
            onClick={() => (v.asksForComment ? setAsking(v.action) : send(v.action))}
          >
            {v.label}
          </button>
        ))
      )}
      {mutation.isError && (
        <span role="alert" className={styles.error}>
          {actionErrorMessage(mutation.error)}
        </span>
      )}
    </div>
  );
}
