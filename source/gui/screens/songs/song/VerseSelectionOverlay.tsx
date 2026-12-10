import React from "react";
import { Modal, Pressable, StyleSheet, TouchableOpacity, useWindowDimensions, View } from "react-native";
import Icon from "react-native-vector-icons/FontAwesome5";
import { Verse } from "../../../../logic/db/models/songs/Songs";
import { SongProcessor } from "../../../../logic/songs/songProcessor";
import { ThemeContextProps, useTheme } from "../../../components/providers/ThemeProvider";
import SafeText from "../../../components/SafeText.tsx";
import { isIOS } from "../../../../logic/utils/utils.ts";

export interface VerseMenuState {
  verse: Verse;
  x: number;
  y: number;
}

interface VerseContextMenuProps {
  menuState: VerseMenuState | null;
  onClose: () => void;
  onFreeSelectText: (verse: Verse) => void;
  onSelectMultipleVerses: (verse: Verse) => void;
  onCopyVerse: (verse: Verse) => void;
}

const MENU_WIDTH = 220;
const MENU_HEIGHT = isIOS ? 110 : 165;
const EDGE_MARGIN = 12;

export const VerseContextMenu: React.FC<VerseContextMenuProps> = ({
                                                                  menuState,
                                                                  onClose,
                                                                  onFreeSelectText,
                                                                  onSelectMultipleVerses,
                                                                  onCopyVerse,
                                                                }) => {
  const styles = createStyles(useTheme());
  const { width: windowWidth, height: windowHeight } = useWindowDimensions();

  if (!menuState) return null;

  const left = Math.min(
    Math.max(EDGE_MARGIN, menuState.x - MENU_WIDTH / 2),
    windowWidth - MENU_WIDTH - EDGE_MARGIN
  );
  const top = Math.min(
    Math.max(EDGE_MARGIN, menuState.y - 20),
    windowHeight - MENU_HEIGHT - EDGE_MARGIN
  );

  return (
    <Modal
      transparent={true}
      visible={true}
      animationType="fade"
      onRequestClose={onClose}
    >
      <Pressable style={styles.backdrop} onPress={onClose}>
        <View style={[styles.popupContainer, { left, top }]} onStartShouldSetResponder={() => true}>
          {isIOS ? null : (
            <TouchableOpacity
              style={styles.popupItem}
              onPress={() => onFreeSelectText(menuState.verse)}
            >
              <Icon name="i-cursor" style={styles.popupItemIcon} />
              <SafeText style={styles.popupItemText}>Free select text</SafeText>
            </TouchableOpacity>
          )}

          <TouchableOpacity
            style={styles.popupItem}
            onPress={() => onSelectMultipleVerses(menuState.verse)}
          >
            <Icon name="check-square" style={styles.popupItemIcon} />
            <SafeText style={styles.popupItemText}>Select verses</SafeText>
          </TouchableOpacity>

          <TouchableOpacity
            style={[styles.popupItem, styles.popupItemLast]}
            onPress={() => onCopyVerse(menuState.verse)}
          >
            <Icon name="copy" style={styles.popupItemIcon} />
            <SafeText style={styles.popupItemText}>Copy verse</SafeText>
          </TouchableOpacity>
        </View>
      </Pressable>
    </Modal>
  );
};

interface VerseSelectionBarProps {
  freeSelectVerse: Verse | undefined;
  isMultiSelectMode: boolean;
  selectedCount: number;
  allSelected: boolean;
  copiedMessage: string | null;
  onExitFreeSelect: () => void;
  onToggleSelectAll: () => void;
  onCopySelected: () => void;
  onCancelMultiSelect: () => void;
}

export const VerseSelectionBar: React.FC<VerseSelectionBarProps> = ({
                                                                      freeSelectVerse,
                                                                      isMultiSelectMode,
                                                                      selectedCount,
                                                                      allSelected,
                                                                      copiedMessage,
                                                                      onExitFreeSelect,
                                                                      onToggleSelectAll,
                                                                      onCopySelected,
                                                                      onCancelMultiSelect,
                                                                    }) => {
  const styles = createStyles(useTheme());

  if (copiedMessage) {
    return (
      <View style={styles.toastContainer} pointerEvents="none">
        <Icon name="check" style={styles.toastIcon} />
        <SafeText style={styles.toastText}>{copiedMessage}</SafeText>
      </View>
    );
  }

  if (freeSelectVerse) {
    const verseName = SongProcessor.verseShortName(freeSelectVerse);
    return (
      <View style={styles.barContainer}>
        <SafeText style={styles.barTitle} numberOfLines={1}>
          {verseName ? `Select text (${verseName})` : "Select text"}
        </SafeText>
        <TouchableOpacity style={[styles.barButton, styles.barPrimaryButton]} onPress={onExitFreeSelect}>
          <SafeText style={styles.barPrimaryButtonText}>Done</SafeText>
        </TouchableOpacity>
      </View>
    );
  }

  if (!isMultiSelectMode) return null;

  return (
    <View style={styles.barContainer}>
      <SafeText style={styles.barTitle}>{selectedCount} selected</SafeText>

      <TouchableOpacity style={styles.barButton} onPress={onToggleSelectAll}>
        <SafeText style={styles.barButtonText}>{allSelected ? "None" : "All"}</SafeText>
      </TouchableOpacity>

      <TouchableOpacity
        style={[styles.barButton, styles.barPrimaryButton, selectedCount === 0 && styles.barButtonDisabled]}
        disabled={selectedCount === 0}
        onPress={onCopySelected}
      >
        <Icon name="copy" style={styles.barPrimaryButtonIcon} />
        <SafeText style={styles.barPrimaryButtonText}>Copy</SafeText>
      </TouchableOpacity>

      <TouchableOpacity style={styles.barButton} onPress={onCancelMultiSelect}>
        <SafeText style={styles.barButtonText}>Cancel</SafeText>
      </TouchableOpacity>
    </View>
  );
};

const createStyles = ({ colors }: ThemeContextProps) => StyleSheet.create({
  backdrop: {
    flex: 1,
    backgroundColor: "rgba(0, 0, 0, 0.25)",
  },
  popupContainer: {
    position: "absolute",
    width: MENU_WIDTH,
    backgroundColor: colors.surface2,
    borderRadius: 8,
    elevation: 8,
    shadowColor: "#000",
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.25,
    shadowRadius: 6,
    overflow: "hidden",
  },
  popupItem: {
    flexDirection: "row",
    paddingHorizontal: 14,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: colors.border.light,
    alignItems: "center",
  },
  popupItemLast: {
    borderBottomWidth: 0,
  },
  popupItemIcon: {
    fontSize: 17,
    color: colors.text.default,
    width: 26,
    textAlign: "center",
  },
  popupItemText: {
    paddingLeft: 10,
    fontSize: 15,
    color: colors.text.default,
  },

  barContainer: {
    flexDirection: "row",
    alignItems: "center",
    backgroundColor: colors.surface2,
    borderBottomWidth: 1,
    borderBottomColor: colors.border.default,
    paddingHorizontal: 16,
    paddingVertical: 10,
    gap: 8,
  },
  barTitle: {
    flex: 1,
    fontSize: 15,
    fontWeight: "600",
    color: colors.text.default,
  },
  barButton: {
    flexDirection: "row",
    alignItems: "center",
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 6,
    backgroundColor: colors.surface1,
    borderWidth: 1,
    borderColor: colors.border.default,
    gap: 6,
  },
  barButtonText: {
    fontSize: 14,
    color: colors.text.default,
  },
  barPrimaryButton: {
    backgroundColor: colors.primary.default,
    borderColor: colors.primary.default,
  },
  barPrimaryButtonIcon: {
    fontSize: 13,
    color: colors.onPrimary,
  },
  barPrimaryButtonText: {
    fontSize: 14,
    fontWeight: "600",
    color: colors.onPrimary,
  },
  barButtonDisabled: {
    opacity: 0.4,
  },

  toastContainer: {
    position: "absolute",
    top: 12,
    alignSelf: "center",
    zIndex: 20,
    elevation: 6,
    flexDirection: "row",
    alignItems: "center",
    backgroundColor: colors.surface2,
    borderWidth: 1,
    borderColor: colors.border.default,
    borderRadius: 20,
    paddingHorizontal: 16,
    paddingVertical: 8,
    gap: 8,
    shadowColor: "#000",
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.2,
    shadowRadius: 4,
  },
  toastIcon: {
    fontSize: 14,
    color: colors.text.success,
  },
  toastText: {
    fontSize: 14,
    color: colors.text.default,
  },
});
