import React, { act } from "react";
import { afterAll, beforeEach, describe, expect, it, jest } from "@jest/globals";
import { Appearance, NativeModules, Platform } from "react-native";
import TestRenderer from "react-test-renderer";
import ThemeProvider, { ThemeContextProps, useTheme } from "../../../source/gui/components/providers/ThemeProvider";
import { darkColors, einkColors, lightColors } from "../../../source/logic/theme";
import { resetEInkDetectionCacheForTests } from "../../../source/logic/utils/eink";
import Settings from "../../../source/settings";

const ThemeProbe: React.FC<{ onRead: (theme: ThemeContextProps) => void }> = ({ onRead }) => {
  onRead(useTheme());
  return null;
};

const renderWithTheme = async (): Promise<ThemeContextProps> => {
  let latest!: ThemeContextProps;
  await act(async () => {
    TestRenderer.create(
      <ThemeProvider>
        <ThemeProbe onRead={(theme) => {
          latest = theme;
        }} />
      </ThemeProvider>
    );
  });
  return latest;
};

describe("ThemeProvider", () => {
  const originalOS = Platform.OS;
  const originalEInkDetector = NativeModules.EInkDetector;
  let colorSchemeSpy: jest.SpiedFunction<typeof Appearance.getColorScheme>;

  beforeEach(() => {
    Platform.OS = "android";
    Settings.theme = "";
    Settings.einkTheme = null;
    resetEInkDetectionCacheForTests();
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: false }),
      isEInkDisplay: jest.fn(async () => false),
    };
    colorSchemeSpy = jest.spyOn(Appearance, "getColorScheme").mockReturnValue("light");
  });

  afterAll(() => {
    Platform.OS = originalOS;
    NativeModules.EInkDetector = originalEInkDetector;
    Settings.theme = "";
    Settings.einkTheme = null;
    resetEInkDetectionCacheForTests();
    colorSchemeSpy?.mockRestore();
  });

  it("uses lightColors by default on non-e-ink light mode", async () => {
    const theme = await renderWithTheme();
    expect(theme.isDark).toBe(false);
    expect(theme.isEink).toBe(false);
    expect(theme.colors).toBe(lightColors);
  });

  it("automatically uses einkColors when an e-ink display is detected in light mode", async () => {
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: true }),
      isEInkDisplay: jest.fn(async () => true),
    };

    const theme = await renderWithTheme();
    expect(theme.isDark).toBe(false);
    expect(theme.isEink).toBe(true);
    expect(theme.colors).toBe(einkColors);
  });

  it("allows user override to enable or disable e-ink theme", async () => {
    Settings.einkTheme = true;
    let theme = await renderWithTheme();
    expect(theme.isEink).toBe(true);
    expect(theme.colors).toBe(einkColors);

    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: true }),
      isEInkDisplay: jest.fn(async () => true),
    };
    resetEInkDetectionCacheForTests();
    Settings.einkTheme = false;
    theme = await renderWithTheme();
    expect(theme.isEink).toBe(false);
    expect(theme.colors).toBe(lightColors);
  });

  it("keeps dark theme precedence over e-ink theme", async () => {
    Settings.einkTheme = true;
    Settings.theme = "dark";
    let theme = await renderWithTheme();
    expect(theme.isDark).toBe(true);
    expect(theme.isEink).toBe(false);
    expect(theme.colors).toBe(darkColors);

    Settings.theme = "";
    colorSchemeSpy.mockReturnValue("dark");
    theme = await renderWithTheme();
    expect(theme.isDark).toBe(true);
    expect(theme.isEink).toBe(false);
    expect(theme.colors).toBe(darkColors);
  });
});
