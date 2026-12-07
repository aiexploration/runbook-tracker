import {useEffect, useMemo, useRef} from 'react';
import type {StepDto, TeamDto} from '../../shared/api/types';
import {formatTime} from '../../shared/time/zones';
import {barGeometry, contentWidthPercent, gridLines, xPercent, type TimelineWindow} from './layout';
import {ActionPopover} from './ActionPopover';
import {StepBar} from './StepBar';
import styles from './Timeline.module.css';

const AXIS_HEIGHT = 24;
const ROW_HEIGHT = 36;
const BAR_OFFSET = 5;

/**
 * The grid is at least this many rows tall, so the action popover can open below a bar even when
 * the team filter leaves one or two rows.
 */
const MIN_ROWS = 3;

interface Props {
  runbookId: number;
  win: TimelineWindow;
  now: number;
  teams: TeamDto[];
  steps: StepDto[];
  selectedStepId: number | null;
  onSelect: (stepId: number) => void;
  popoverOpen: boolean;
  onClosePopover: () => void;
}

/**
 * One row per team, one bar per step, a grid every N minutes and a dotted now line. The panel
 * keeps the window's width; spans longer than 8 hours scroll sideways inside it.
 */
export function TimelineGrid({
  runbookId,
  win,
  now,
  teams,
  steps,
  selectedStepId,
  onSelect,
  popoverOpen,
  onClosePopover,
}: Props): JSX.Element {
  const scroller = useRef<HTMLDivElement>(null);
  const rowOf = useMemo(() => new Map(teams.map((t, i) => [t.id, i])), [teams]);
  const colourOf = useMemo(() => new Map(teams.map((t) => [t.id, t.colour])), [teams]);
  const lines = useMemo(() => gridLines(win), [win]);
  const nowVisible = now > win.from && now < win.to;
  const selected = steps.find((s) => s.id === selectedStepId);
  const selectedRow = selected ? rowOf.get(selected.teamId) : undefined;
  const selectedGeo = selected
    ? barGeometry(win, Date.parse(selected.plannedStart), Date.parse(selected.plannedEnd))
    : null;

  // Bring "now" into view whenever the window changes.
  useEffect(() => {
    const el = scroller.current;
    if (el && nowVisible) {
      el.scrollLeft = (xPercent(win, now) / 100) * el.scrollWidth - el.clientWidth / 2;
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- only when the window moves
  }, [win.from, win.to]);

  return (
    <div className={styles.panel}>
      <div className={styles.labels}>
        <div style={{height: AXIS_HEIGHT}} />
        {teams.map((t) => (
          <div key={t.id} className={styles.label} title={t.name}>
            <span className={styles.swatch} style={{background: t.colour}} />
            {t.name}
          </div>
        ))}
      </div>
      <div className={styles.scroller} ref={scroller} data-testid="timeline-scroller">
        <div
          className={styles.content}
          style={{width: `${contentWidthPercent(win)}%`, height: AXIS_HEIGHT + Math.max(teams.length, MIN_ROWS) * ROW_HEIGHT + 8}}
        >
          {teams.map((t, i) => (
            <div key={t.id} className={styles.row} style={{top: AXIS_HEIGHT + i * ROW_HEIGHT}} />
          ))}
          {lines.map((l) => (
            <div key={l.t}>
              <div className={l.major ? styles.gridMajor : styles.gridMinor} style={{left: `${l.left}%`}} />
              {l.label && (
                <div className={styles.gridLabel} style={{left: `${l.left}%`}}>
                  {l.label}
                </div>
              )}
            </div>
          ))}
          {steps.map((s) => {
            const row = rowOf.get(s.teamId);
            const geo = barGeometry(win, Date.parse(s.plannedStart), Date.parse(s.plannedEnd));
            if (row === undefined || !geo) {
              return null;
            }
            return (
              <StepBar
                key={s.id}
                step={s}
                left={geo.left}
                width={geo.width}
                top={AXIS_HEIGHT + row * ROW_HEIGHT + BAR_OFFSET}
                teamColour={colourOf.get(s.teamId) ?? '#B4B2A9'}
                selected={s.id === selectedStepId}
                onSelect={onSelect}
              />
            );
          })}
          {popoverOpen && selected && selectedGeo && selectedRow !== undefined && (
            <ActionPopover
              runbookId={runbookId}
              step={selected}
              left={selectedGeo.left}
              top={
                AXIS_HEIGHT +
                selectedRow * ROW_HEIGHT +
                (selectedRow < Math.max(teams.length, MIN_ROWS) - 2 ? ROW_HEIGHT : -ROW_HEIGHT + BAR_OFFSET)
              }
              onClose={onClosePopover}
            />
          )}
          {nowVisible && (
            <div className={styles.now} style={{left: `${xPercent(win, now)}%`}} data-testid="now-line">
              <span className={styles.nowLabel}>{formatTime(win.zone, now)}</span>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
