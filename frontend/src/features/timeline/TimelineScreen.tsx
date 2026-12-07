import {useMemo, useState} from 'react';
import type {RunbookDto} from '../../shared/api/types';
import {useNow} from '../../shared/time/useNow';
import {useLiveUpdates} from '../live';
import {useStepsInWindow, useTeams} from '../steps';
import {filterByTeam, teamsToShow, type TeamSelection} from '../teamFilter';
import type {TimelineWindow} from './layout';
import {Legend} from './Legend';
import {TimelineGrid} from './TimelineGrid';
import {TimelineToolbar} from './TimelineToolbar';
import styles from './Timeline.module.css';

interface Props {
  runbook: RunbookDto;
  selectedStepId: number | null;
  onSelect: (stepId: number) => void;
  win: TimelineWindow;
  onWindowChange: (win: TimelineWindow) => void;
  /** Show only this team's row and steps; null shows every team. */
  teamId?: TeamSelection;
}

/** The live timeline for one runbook: toolbar, legend, grid and on-bar actions. */
export function TimelineScreen({runbook, selectedStepId, onSelect, win, onWindowChange, teamId = null}: Props): JSX.Element {
  const now = useNow();
  const [popoverOpen, setPopoverOpen] = useState(false);
  const teams = useTeams();
  const steps = useStepsInWindow(runbook.id, win.from, win.to);
  useLiveUpdates(runbook.id);
  const shownTeams = useMemo(() => teamsToShow(teams.data ?? [], teamId), [teams.data, teamId]);
  const shownSteps = useMemo(() => filterByTeam(steps.data ?? [], teamId), [steps.data, teamId]);

  return (
    <section aria-label="Timeline">
      <TimelineToolbar
        win={win}
        onChange={onWindowChange}
        now={now}
        runbookWindow={{start: Date.parse(runbook.windowStart), end: Date.parse(runbook.windowEnd)}}
      />
      <Legend gridMinutes={win.gridMinutes} />
      {(teams.isError || steps.isError) && (
        <p role="alert" className={styles.error}>
          Could not load the timeline. It will retry automatically.
        </p>
      )}
      <TimelineGrid
        runbookId={runbook.id}
        win={win}
        now={now}
        teams={shownTeams}
        steps={shownSteps}
        selectedStepId={selectedStepId}
        onSelect={(id) => {
          onSelect(id);
          setPopoverOpen(true);
        }}
        popoverOpen={popoverOpen}
        onClosePopover={() => setPopoverOpen(false)}
      />
    </section>
  );
}
