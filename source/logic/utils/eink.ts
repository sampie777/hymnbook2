import { NativeModules, Platform } from "react-native";
import Settings from "../../settings";

interface EInkDetectorNativeModule {
  getConstants?: () => { isEInk?: boolean };
  isEInkDisplay?: () => Promise<boolean>;
}

const getNativeDetector = (): EInkDetectorNativeModule | undefined =>
  NativeModules.EInkDetector as EInkDetectorNativeModule | undefined;

const readInitialEInkState = (): boolean => {
  if (Platform.OS !== "android") return false;
  const constants = getNativeDetector()?.getConstants?.();
  return constants?.isEInk === true;
};

let cachedIsEInkDisplay: boolean | undefined;

export const isEInkDisplay = (): boolean => {
  if (cachedIsEInkDisplay === undefined) {
    cachedIsEInkDisplay = readInitialEInkState();
  }
  return cachedIsEInkDisplay;
};

export const detectEInkDisplay = async (): Promise<boolean> => {
  if (Platform.OS !== "android") {
    cachedIsEInkDisplay = false;
    return false;
  }

  const detector = getNativeDetector();
  if (!detector?.isEInkDisplay) {
    cachedIsEInkDisplay = readInitialEInkState();
    return cachedIsEInkDisplay;
  }

  try {
    const detected = await detector.isEInkDisplay();
    cachedIsEInkDisplay = Boolean(detected);
    return cachedIsEInkDisplay;
  } catch {
    cachedIsEInkDisplay = readInitialEInkState();
    return cachedIsEInkDisplay;
  }
};

export const resetEInkDetectionCacheForTests = () => {
  cachedIsEInkDisplay = undefined;
};

export const isEInkThemeOverridden = (): boolean =>
  Settings.einkTheme !== null;

export const isEInkThemeEnabled = (): boolean => {
  if (Settings.einkTheme !== null) {
    return Settings.einkTheme;
  }
  return isEInkDisplay();
};
