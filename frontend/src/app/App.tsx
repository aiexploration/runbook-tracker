import {useTheme} from '../shared/theme/ThemeProvider';
import styles from './App.module.css';

/** Application shell. Feature screens are mounted in the main area. */
export function App(): JSX.Element {
  const {skin, setSkin} = useTheme();
  return (
    <div className={styles.shell}>
      <header className={styles.header}>
        <h1 className={styles.title}>Runbook Tracker</h1>
        <label className={styles.skin}>
          Skin{' '}
          <select value={skin} onChange={(e) => setSkin(e.target.value === 'dark' ? 'dark' : 'light')}>
            <option value="light">Light</option>
            <option value="dark">Dark</option>
          </select>
        </label>
      </header>
      <main className={styles.main}>
        <p>Select a runbook to start tracking.</p>
      </main>
    </div>
  );
}
