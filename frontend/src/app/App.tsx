import {useEffect, useState} from 'react';
import {useAllSteps, useRunbooks, useTeams} from '../features/steps';
import {Checklist} from '../features/checklist';
import {ConfigPanel, useSyncedSettings} from '../features/config';
import {StepDetailPanel} from '../features/stepDetail';
import {filterByTeam, TeamFilter, useTeamFilter, type TeamSelection} from '../features/teamFilter';
import {defaultWindow, TimelineScreen, type TimelineWindow} from '../features/timeline';
import {useTheme} from '../shared/theme/ThemeProvider';
import styles from './App.module.css';

/** Application shell: runbook picker, skin switch and the tracking screens. */
export function App(): JSX.Element {
  const {skin, setSkin} = useTheme();
  const runbooks = useRunbooks();
  const [runbookId, setRunbookId] = useState<number | null>(null);
  const [selectedStepId, setSelectedStepId] = useState<number | null>(null);
  const [win, setWin] = useState<TimelineWindow>(() => defaultWindow(Date.now()));
  const [showConfig, setShowConfig] = useState(false);
  const teams = useTeams();
  const [teamId, setTeamId] = useTeamFilter(teams.data);
  useSyncedSettings(win, setWin);

  useEffect(() => {
    if (runbookId === null && runbooks.data?.length) {
      setRunbookId(runbooks.data[0].id);
    }
  }, [runbookId, runbooks.data]);

  const runbook = runbooks.data?.find((r) => r.id === runbookId);
  // Shares the checklist's query, so this adds no request.
  const allSteps = useAllSteps(runbookId ?? 0, runbookId !== null);
  const stepList = allSteps.data ?? [];

  const changeTeam = (next: TeamSelection): void => {
    setTeamId(next);
    const selected = stepList.find((s) => s.id === selectedStepId);
    if (next !== null && selected && selected.teamId !== next) {
      setSelectedStepId(null);
    }
  };

  return (
    <div className={styles.shell}>
      <header className={styles.header}>
        <h1 className={styles.title}>Runbook Tracker</h1>
        <label>
          Runbook{' '}
          <select
            aria-label="Runbook"
            value={runbookId ?? ''}
            onChange={(e) => {
              setRunbookId(Number(e.target.value));
              setSelectedStepId(null);
            }}
          >
            {(runbooks.data ?? []).map((r) => (
              <option key={r.id} value={r.id}>
                {r.name}
              </option>
            ))}
          </select>
        </label>
        <TeamFilter
          teams={teams.data ?? []}
          value={teamId}
          onChange={changeTeam}
          counts={allSteps.data ? {shown: filterByTeam(stepList, teamId).length, total: stepList.length} : undefined}
        />
        <button type="button" className={styles.skin} aria-expanded={showConfig} onClick={() => setShowConfig((v) => !v)}>
          Configure colours
        </button>
        <label>
          Skin{' '}
          <select
            aria-label="Skin"
            value={skin}
            onChange={(e) => setSkin(e.target.value === 'dark' ? 'dark' : 'light')}
          >
            <option value="light">Light</option>
            <option value="dark">Dark</option>
          </select>
        </label>
      </header>
      <main className={styles.main}>
        {showConfig && <ConfigPanel />}
        {runbooks.isError && <p role="alert">Could not load runbooks. Is the backend running?</p>}
        {runbooks.data?.length === 0 && <p>No runbooks yet. Import one to start tracking.</p>}
        {runbook && (
          <>
            <TimelineScreen
              runbook={runbook}
              selectedStepId={selectedStepId}
              onSelect={setSelectedStepId}
              win={win}
              onWindowChange={setWin}
              teamId={teamId}
            />
            <StepDetailPanel runbookId={runbook.id} stepId={selectedStepId} zone={win.zone} />
            <Checklist
              runbookId={runbook.id}
              zone={win.zone}
              selectedStepId={selectedStepId}
              onSelect={setSelectedStepId}
              teamId={teamId}
            />
          </>
        )}
      </main>
    </div>
  );
}
