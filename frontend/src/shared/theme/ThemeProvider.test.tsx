import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {describe, expect, it} from 'vitest';
import {ThemeProvider, useTheme} from './ThemeProvider';

function SkinSwitch(): JSX.Element {
  const {skin, setSkin} = useTheme();
  return <button onClick={() => setSkin(skin === 'light' ? 'dark' : 'light')}>{skin}</button>;
}

describe('ThemeProvider', () => {
  it('defaults to the light skin and sets CSS variables', () => {
    render(
      <ThemeProvider>
        <SkinSwitch />
      </ThemeProvider>,
    );

    expect(screen.getByRole('button')).toHaveTextContent('light');
    expect(document.documentElement.style.getPropertyValue('--bg')).toBe('#ffffff');
    expect(document.documentElement.style.getPropertyValue('--status-started-fill')).toBe(
      '#FFD8A8',
    );
  });

  it('switches every token to the dark skin', async () => {
    render(
      <ThemeProvider>
        <SkinSwitch />
      </ThemeProvider>,
    );

    await userEvent.click(screen.getByRole('button'));

    expect(document.documentElement.dataset.skin).toBe('dark');
    expect(document.documentElement.style.getPropertyValue('--bg')).toBe('#1b1c1e');
    expect(document.documentElement.style.getPropertyValue('--status-completed-late-fill')).toBe(
      '#4F2A2A',
    );
  });
});
