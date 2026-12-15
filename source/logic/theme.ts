import { ColorValue } from "react-native";
import { isIOS } from "./utils/utils.ts";

export interface ThemeColors {
  primary: {
    default: ColorValue,
    variant: ColorValue,
    light: ColorValue,
  },
  background: ColorValue,
  surface1: ColorValue,
  surface2: ColorValue,
  surface3: ColorValue,
  onPrimary: ColorValue,
  text: {
    default: ColorValue,
    light: ColorValue,
    lighter: ColorValue,
    disabled: ColorValue,
    header: ColorValue,
    highlighted: {
      foreground: ColorValue,
      background: ColorValue,
    },
    success: ColorValue,
    warning: ColorValue,
    error: ColorValue,
  },
  verseTitle: ColorValue,
  url: ColorValue,
  button: {
    default: ColorValue,
    variant: ColorValue,
  },
  border: {
    default: ColorValue,
    light: ColorValue,
    variant: ColorValue,
    lightVariant: ColorValue,
  },
  notes: {
    color: ColorValue,
    lines: ColorValue,
  },
  switchComponent: {
    thumb: ColorValue,
    background?: ColorValue,
  },
}

export const lightColors: ThemeColors = {
  primary: {
    default: "dodgerblue",
    variant: "dodgerblue",
    light: "#63adff"
  },
  background: "#f1f1f1",
  surface1: "#fbfbfb",
  surface2: "#ffffff",
  surface3: "#707070",
  onPrimary: "#fff",
  text: {
    default: "#000",
    light: "#555",
    lighter: "#8d8d8e",
    disabled: "#ccc",
    header: "#1c1c1c",
    highlighted: {
      foreground: "#000",
      background: "#ccc"
    },
    success: "#0b0",
    warning: "#ff9100",
    error: "#fb4141",
  },
  verseTitle: "#333",
  url: "#57a4fd",
  button: {
    default: "#fcfcfc",
    variant: "#f5f5f5"
  },
  border: {
    default: "#ddd",
    light: "#eee",
    variant: "#ccc",
    lightVariant: "#ccc",
  },
  notes: {
    color: "#222",
    lines: "#444"
  },
  switchComponent: {
    thumb: isIOS ? "#fff" : "dodgerblue",
    background: "#eee"
  },
};

export const darkColors: ThemeColors = {
  primary: {
    default: "dodgerblue",
    variant: "#1576d5",
    light: "#2776cc"
  },
  background: "#121212",
  surface1: "#1f1f1f",
  surface2: "#222222",
  surface3: "#262626",
  onPrimary: "#eee",
  text: {
    default: "#eee",
    light: "#ccc",
    lighter: "#ccc",
    disabled: "#6a6a6a",
    header: "#eee",
    highlighted: {
      foreground: "#fff",
      background: "#6a6a6a"
    },
    success: "#0b0",
    warning: "#ff9100",
    error: "#ff7272",
  },
  verseTitle: "#e0e0e0",
  url: "#57a4fd",
  button: {
    default: "#3a3a3a",
    variant: "#303030"
  },
  border: {
    default: "#202020",
    light: "#202020",
    variant: "#aaa",
    lightVariant: "#777",
  },
  notes: {
    color: "#d0d0d0",
    lines: "#888"
  },
  switchComponent: {
    thumb: isIOS ? "#fff" : "dodgerblue",
    background: undefined
  },
};

export const einkColors: ThemeColors = {
  ...lightColors,
  primary: {
    default: "dodgerblue",
    variant: "dodgerblue",
    light: "#2776cc"
  },
  background: "#ffffff",
  surface1: "#ffffff",
  surface2: "#ffffff",
  surface3: "#444444",
  text: {
    ...lightColors.text,
    light: "#333333",
    lighter: "#555555",
    disabled: "#999999",
    header: "#000000",
    highlighted: {
      foreground: "#ffffff",
      background: "#222222"
    },
    success: "#008800",
    warning: "#cc6600",
    error: "#cc0000",
  },
  verseTitle: "#000000",
  url: "#1576d5",
  button: {
    default: "#ffffff",
    variant: "#ffffff"
  },
  border: {
    default: "#888888",
    light: "#aaaaaa",
    variant: "#555555",
    lightVariant: "#888888",
  },
  notes: {
    color: "#000000",
    lines: "#222222"
  },
  switchComponent: {
    thumb: isIOS ? "#ffffff" : "dodgerblue",
    background: "#cccccc"
  },
};

export interface ThemeFontFamilies {
  sansSerif: string,
  sansSerifLight: string,
  sansSerifThin: string,
}

export const defaultFontFamilies: ThemeFontFamilies = {
  sansSerif: "Roboto-Regular-Extended",
  sansSerifLight: "Roboto-Light",
  sansSerifThin: "Roboto-Thin"
};
