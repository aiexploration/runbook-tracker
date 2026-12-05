import {createContext, useContext, useEffect, useMemo, useState, type ReactNode} from 'react';
import {cssVariables, DEFAULT_STATUS_STYLES, type Skin, type StatusStyles} from './theme';

interface ThemeContextValue {
  skin: Skin;
  setSkin: (skin: Skin) => void;
  statusStyles: StatusStyles;
  setStatusStyles: (skin: Skin, styles: StatusStyles) => void;
}

const ThemeContext = createContext<ThemeContextValue | null>(null);

/**
 * Applies the current skin and status colours as CSS custom properties on the document root.
 * Light is the default skin.
 */
export function ThemeProvider({
  children,
  initialSkin = 'light',
}: {
  children: ReactNode;
  initialSkin?: Skin;
}): JSX.Element {
  const [skin, setSkin] = useState<Skin>(initialSkin);
  const [styles, setStyles] = useState(DEFAULT_STATUS_STYLES);

  useEffect(() => {
    const root = document.documentElement;
    root.style.colorScheme = skin;
    root.dataset.skin = skin;
    for (const [name, value] of Object.entries(cssVariables(skin, styles[skin]))) {
      root.style.setProperty(name, value);
    }
  }, [skin, styles]);

  const value = useMemo<ThemeContextValue>(
    () => ({
      skin,
      setSkin,
      statusStyles: styles[skin],
      setStatusStyles: (target, next) => setStyles((all) => ({...all, [target]: next})),
    }),
    [skin, styles],
  );
  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme(): ThemeContextValue {
  const value = useContext(ThemeContext);
  if (!value) {
    throw new Error('useTheme must be used inside ThemeProvider');
  }
  return value;
}
