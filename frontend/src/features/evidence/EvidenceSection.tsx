import {useState, type DragEvent} from 'react';
import {formatDay, formatTime, type ZoneKey} from '../../shared/time/zones';
import {ACCEPTED, formatSize, oversized, useEvidence, useUploadEvidence} from './api';
import styles from './Evidence.module.css';

interface Props {
  stepId: number;
  zone: ZoneKey;
  required: boolean;
}

/** Evidence for one step: drop or pick files, then list and download them. */
export function EvidenceSection({stepId, zone, required}: Props): JSX.Element {
  const list = useEvidence(stepId);
  const upload = useUploadEvidence(stepId);
  const [problem, setProblem] = useState<string | null>(null);
  const [dragging, setDragging] = useState(false);

  const send = (files: File[]): void => {
    if (files.length === 0) {
      return;
    }
    const tooBig = oversized(files);
    if (tooBig.length > 0) {
      setProblem(`${tooBig.map((f) => f.name).join(', ')} is larger than 20 MB.`);
      return;
    }
    setProblem(null);
    upload.mutate(files);
  };

  const onDrop = (e: DragEvent<HTMLLabelElement>): void => {
    e.preventDefault();
    setDragging(false);
    send(Array.from(e.dataTransfer.files));
  };

  const items = list.data ?? [];
  return (
    <div className={styles.section}>
      <h3 className={styles.heading}>
        Evidence {required && <span className={items.length ? styles.ok : styles.needed}>{items.length ? '· provided' : '· required'}</span>}
      </h3>
      <label
        className={dragging ? `${styles.drop} ${styles.dragging}` : styles.drop}
        onDragOver={(e) => {
          e.preventDefault();
          setDragging(true);
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={onDrop}
      >
        {upload.isPending ? 'Uploading…' : 'Drop screenshots, logs or documents here, or choose files'}
        <input
          type="file"
          multiple
          accept={ACCEPTED}
          aria-label="Add evidence"
          className={styles.input}
          onChange={(e) => {
            send(Array.from(e.target.files ?? []));
            e.target.value = '';
          }}
        />
      </label>
      {(problem || upload.isError) && (
        <p role="alert" className={styles.error}>
          {problem ?? upload.error?.details[0] ?? upload.error?.message}
        </p>
      )}
      {items.length > 0 && (
        <ul className={styles.list}>
          {items.map((e) => (
            <li key={e.id}>
              <a href={`/api/v1/evidence/${e.id}/content`} download>
                {e.fileName}
              </a>{' '}
              <span className={styles.meta}>
                {formatSize(e.sizeBytes)} · {e.uploadedBy} · {formatDay(zone, Date.parse(e.uploadedAt))}{' '}
                {formatTime(zone, Date.parse(e.uploadedAt))}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
