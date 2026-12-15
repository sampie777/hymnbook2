import { afterAll, beforeEach, describe, expect, it, jest } from "@jest/globals";
import { NativeModules, Platform } from "react-native";
import Settings from "../../../source/settings";
import {
  detectEInkDisplay,
  isEInkDisplay,
  isEInkThemeEnabled,
  isEInkThemeOverridden,
  resetEInkDetectionCacheForTests,
} from "../../../source/logic/utils/eink";

describe("eink utils", () => {
  const originalOS = Platform.OS;
  const originalEInkDetector = NativeModules.EInkDetector;

  beforeEach(() => {
    Platform.OS = "android";
    Settings.einkTheme = null;
    resetEInkDetectionCacheForTests();
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: false }),
      isEInkDisplay: jest.fn(async () => false),
    };
  });

  afterAll(() => {
    Platform.OS = originalOS;
    NativeModules.EInkDetector = originalEInkDetector;
    Settings.einkTheme = null;
    resetEInkDetectionCacheForTests();
  });

  it("reads synchronous native constants on Android", () => {
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: true }),
    };

    expect(isEInkDisplay()).toBe(true);
  });

  it("returns false on non-Android platforms", async () => {
    Platform.OS = "ios";
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: true }),
      isEInkDisplay: jest.fn(async () => true),
    };

    expect(isEInkDisplay()).toBe(false);
    expect(await detectEInkDisplay()).toBe(false);
  });

  it("updates cached state via detectEInkDisplay", async () => {
    const isEInkDisplayMock = jest.fn(async () => true);
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: false }),
      isEInkDisplay: isEInkDisplayMock,
    };

    expect(isEInkDisplay()).toBe(false);
    expect(await detectEInkDisplay()).toBe(true);
    expect(isEInkDisplay()).toBe(true);
    expect(isEInkDisplayMock).toHaveBeenCalledTimes(1);
  });

  it("uses auto-detection when Settings.einkTheme is null and respects overrides", async () => {
    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: true }),
    };

    expect(isEInkThemeOverridden()).toBe(false);
    expect(isEInkThemeEnabled()).toBe(true);

    Settings.einkTheme = false;
    expect(isEInkThemeOverridden()).toBe(true);
    expect(isEInkThemeEnabled()).toBe(false);

    NativeModules.EInkDetector = {
      getConstants: () => ({ isEInk: false }),
    };
    resetEInkDetectionCacheForTests();
    Settings.einkTheme = true;
    expect(isEInkThemeOverridden()).toBe(true);
    expect(isEInkThemeEnabled()).toBe(true);
  });
});
