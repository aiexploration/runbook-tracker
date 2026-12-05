/**
 * Design tokens for the two skins. Components read these only as CSS custom properties
 * (`var(--bg)` etc.), so a new skin is a new entry here and nothing else changes.
 */
export type Skin = 'light' | 'dark';

/** Display statuses that have their own colours. Upcoming and blocked use the team colour. */
export type StyledStatus =
  | 'STARTED'
  | 'COMPLETED'
  | 'COMPLETED_LATE'
  | 'OVERDUE'
  | 'POSTPONED'
  | 'FAILED'
  | 'SKIPPED';

export interface StatusStyle {
  fill: string;
  text: string;
}

export type StatusStyles = Record<StyledStatus, StatusStyle>;

export const SKIN_TOKENS: Record<Skin, Record<string, string>> = {
  light: {
    bg: '#ffffff',
    fg: '#222222',
    muted: '#6b6b6b',
    line: '#ececec',
    panel: '#fafafa',
    control: '#ffffff',
    border: '#cccccc',
    'grid-major': '#dddddd',
    'grid-minor': '#f2f2f2',
    'upcoming-text': '#3a3a3a',
    'upcoming-mix': '45%',
    'action-go': '#EAF3DE',
    'action-go-border': '#97C459',
    'action-bad': '#FCEBEB',
    'action-bad-border': '#F09595',
    'selected-row': '#EEF4FB',
    accent: '#185FA5',
    'danger-text': '#A32D2D',
    stripe: 'rgba(255,255,255,.65)',
    popover: '#ffffff',
    'now-line': '#E24B4A',
  },
  dark: {
    bg: '#1b1c1e',
    fg: '#e8e6e1',
    muted: '#a3a19b',
    line: '#2e2f32',
    panel: '#232427',
    control: '#2a2b2e',
    border: '#47484c',
    'grid-major': '#3d3e42',
    'grid-minor': '#28292c',
    'upcoming-text': '#f1efea',
    'upcoming-mix': '42%',
    'action-go': '#24361b',
    'action-go-border': '#3B6D11',
    'action-bad': '#3d1d1d',
    'action-bad-border': '#791F1F',
    'selected-row': '#1d2b3a',
    accent: '#85B7EB',
    'danger-text': '#F09595',
    stripe: 'rgba(0,0,0,.35)',
    popover: '#2a2b2e',
    'now-line': '#E24B4A',
  },
};

/** Defaults; the backend's status_style table can override them per skin. */
export const DEFAULT_STATUS_STYLES: Record<Skin, StatusStyles> = {
  light: {
    STARTED: {fill: '#FFD8A8', text: '#C2410C'},
    COMPLETED: {fill: '#DCEFD8', text: '#5F875B'},
    COMPLETED_LATE: {fill: '#F4CFCF', text: '#9A4B4B'},
    OVERDUE: {fill: '#E24B4A', text: '#FFFFFF'},
    POSTPONED: {fill: '#E24B4A', text: '#FFFFFF'},
    FAILED: {fill: '#8E1F1F', text: '#FFFFFF'},
    SKIPPED: {fill: '#EEEEEE', text: '#6B6B6B'},
  },
  dark: {
    STARTED: {fill: '#5C3A16', text: '#FDBA74'},
    COMPLETED: {fill: '#2F4A2C', text: '#A9D3A6'},
    COMPLETED_LATE: {fill: '#4F2A2A', text: '#F09595'},
    OVERDUE: {fill: '#C0392B', text: '#FFFFFF'},
    POSTPONED: {fill: '#C0392B', text: '#FFFFFF'},
    FAILED: {fill: '#6E1414', text: '#FFFFFF'},
    SKIPPED: {fill: '#2C2D30', text: '#A3A19B'},
  },
};

/** CSS custom properties for a skin and its status styles, ready to set on :root. */
export function cssVariables(skin: Skin, styles: StatusStyles): Record<string, string> {
  const vars: Record<string, string> = {};
  for (const [name, value] of Object.entries(SKIN_TOKENS[skin])) {
    vars[`--${name}`] = value;
  }
  for (const [status, style] of Object.entries(styles)) {
    const key = status.toLowerCase().replace('_', '-');
    vars[`--status-${key}-fill`] = style.fill;
    vars[`--status-${key}-text`] = style.text;
  }
  return vars;
}
