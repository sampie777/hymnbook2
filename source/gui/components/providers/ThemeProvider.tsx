import React, { PropsWithChildren, useEffect, useRef, useState } from "react";
import { Appearance, NativeEventSubscription } from "react-native";
import {
  darkColors,
  defaultFontFamilies,
  einkColors,
  lightColors,
  ThemeColors,
  ThemeFontFamilies
} from "../../../logic/theme";
import { detectEInkDisplay, isEInkThemeEnabled } from "../../../logic/utils/eink";
import Settings from "../../../settings";

export interface ThemeContextProps {
  isDark: boolean;
  isEink: boolean;
  colors: ThemeColors;
  reload: () => void;
  fontFamily: ThemeFontFamilies;
}

export const ThemeContext = React.createContext<ThemeContextProps>({
  isDark: false,
  isEink: false,
  colors: lightColors,
  reload: () => undefined,
  fontFamily: defaultFontFamilies
});

const getIsDarkTheme = (): boolean => {
  if (Settings.theme !== "") {
    return Settings.theme === "dark";
  }
  return Appearance.getColorScheme() === "dark";
};

const getThemeState = () => {
  const isDark = getIsDarkTheme();
  return {
    isDark,
    isEink: !isDark && isEInkThemeEnabled(),
  };
};

const ThemeProvider: React.FC<PropsWithChildren> = ({ children }) => {
  const appearanceEventSubscription = useRef<NativeEventSubscription>(undefined);
  const [themeState, setThemeState] = useState(getThemeState);

  useEffect(() => {
    onLaunch();
    return onExit;
  }, []);

  const onLaunch = () => {
    appearanceEventSubscription.current = Appearance.addChangeListener(handleSystemThemeChange);
    detectEInkDisplay().then(() => loadTheme());
  };

  const onExit = () => {
    appearanceEventSubscription.current?.remove();
  };

  const handleSystemThemeChange = () => {
    loadTheme();
  };

  const loadTheme = () => {
    const next = getThemeState();
    setThemeState(prev =>
      prev.isDark === next.isDark && prev.isEink === next.isEink ? prev : next
    );
  };

  const colors = themeState.isDark
    ? darkColors
    : (themeState.isEink ? einkColors : lightColors);

  const defaultContext: ThemeContextProps = {
    isDark: themeState.isDark,
    isEink: themeState.isEink,
    colors,
    reload: () => loadTheme(),
    fontFamily: defaultFontFamilies
  };

  return (
    <ThemeContext.Provider value={defaultContext}>
      {children}
    </ThemeContext.Provider>
  );
};

export default ThemeProvider;

export const useTheme = () => React.useContext(ThemeContext);
