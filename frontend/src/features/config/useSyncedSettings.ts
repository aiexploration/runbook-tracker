import {useEffect, useRef} from 'react';
import {useTheme} from '../../shared/theme/ThemeProvider';
import {DEFAULT_STATUS_STYLES} from '../../shared/theme/theme';
import type {TimelineWindow} from '../timeline';
import {toStatusStyles, usePreferences, useSavePreferences, useStatusStyles} from './api';

/**
 * Keeps the screen and the server in step: loads the user's saved skin, zone, grid and window
 * once, applies the skin's stored status colours, and saves changes the user makes.
 */
export function useSyncedSettings(win: TimelineWindow, setWin: (w: TimelineWindow) => void): void {
  const {skin, setSkin, setStatusStyles} = useTheme();
  const prefs = usePreferences();
  const save = useSavePreferences();
  const styles = useStatusStyles(skin);
  const loaded = useRef(false);

  // Apply saved preferences once.
  useEffect(() => {
    if (prefs.data && !loaded.current) {
      loaded.current = true;
      setSkin(prefs.data.skin === 'DARK' ? 'dark' : 'light');
      setWin({
        ...win,
        zone: prefs.data.timezone,
        gridMinutes: prefs.data.gridMinutes,
        to: win.from + prefs.data.windowHours * 3_600_000,
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- apply once when preferences arrive
  }, [prefs.data]);

  // Save when the user changes something, after the initial load.
  useEffect(() => {
    if (!loaded.current) {
      return;
    }
    const next = {
      timezone: win.zone,
      gridMinutes: win.gridMinutes,
      windowHours: prefs.data?.windowHours ?? 8,
      skin: skin === 'dark' ? 'DARK' : 'LIGHT',
    } as const;
    const current = prefs.data;
    if (current && (current.timezone !== next.timezone || current.gridMinutes !== next.gridMinutes || current.skin !== next.skin)) {
      save.mutate(next);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- save only on user-visible changes
  }, [win.zone, win.gridMinutes, skin]);

  // Apply the skin's stored status colours.
  useEffect(() => {
    if (styles.data) {
      setStatusStyles(skin, {...DEFAULT_STATUS_STYLES[skin], ...toStatusStyles(styles.data)});
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- setStatusStyles is stable in intent
  }, [styles.data, skin]);
}
