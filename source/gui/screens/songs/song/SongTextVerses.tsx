import React, { memo, useRef } from "react";
import { GestureResponderEvent, LayoutChangeEvent, Pressable, StyleSheet, View } from "react-native";
import Animated, { SharedValue, useAnimatedStyle } from "react-native-reanimated";
import { Verse } from "../../../../logic/db/models/songs/Songs";
import Settings from "../../../../settings";
import { isVerseInList } from "../../../../logic/songs/versePicker";
import { getVerseType, VerseType } from "../../../../logic/songs/utils";
import { SongProcessor } from "../../../../logic/songs/songProcessor";
import { ThemeContextProps, useTheme } from "../../../components/providers/ThemeProvider";
import { renderTextWithCustomReplacements } from "../../../components/utils";
import { AnimatedSafeText } from "../../../components/SafeText";
import { isAndroid } from "../../../../logic/utils/utils.ts";
import { useHighlightAnimatedStyle, VerseStyleValues } from "./verseStyles.ts";

interface SongTextVersesProps {
  verses: Verse[];
  scale: SharedValue<number>;
  selectedVerses: Verse[];
  highlightText?: string;
  highlightProgress?: SharedValue<number>;
  onVerseOffset?: (verse: Verse, y: number) => void;
  onLayout?: (e: LayoutChangeEvent) => void;
  freeSelectVerseId?: number | null;
  isMultiSelectMode?: boolean;
  selectedCopyVerseIds?: Set<number>;
  onVerseLongPress?: (verse: Verse, event: GestureResponderEvent) => void;
  onVersePress?: (verse: Verse) => void;
}

const SongTextVerses: React.FC<SongTextVersesProps> = ({
                                                         verses,
                                                         scale,
                                                         selectedVerses,
                                                         highlightText,
                                                         highlightProgress,
                                                         onVerseOffset,
                                                         onLayout,
                                                         freeSelectVerseId,
                                                         isMultiSelectMode = false,
                                                         selectedCopyVerseIds,
                                                         onVerseLongPress,
                                                         onVersePress,
                                                       }) => {
  const theme = useTheme();
  const styles = createStyles(theme);
  const highlightAnimatedStyle = useHighlightAnimatedStyle(highlightProgress);
  const containerYRef = useRef(0);
  const relativeOffsetsRef = useRef<Map<number, number>>(new Map());

  const animatedStyle = {
    verseContainer: useAnimatedStyle(() => ({
      paddingTop: scale.value * VerseStyleValues.container.paddingTop,
      paddingBottom: scale.value * (isAndroid ? 34 : VerseStyleValues.container.paddingBottom)
    })),
    title: useAnimatedStyle(() => ({
      fontSize: scale.value * VerseStyleValues.title.fontSize,
      lineHeight: scale.value * VerseStyleValues.title.lineHeight,
    })),
    titleLarge: useAnimatedStyle(() => ({
      fontSize: scale.value * VerseStyleValues.titleLarge.fontSize,
      lineHeight: scale.value * VerseStyleValues.titleLarge.lineHeight,
    })),
    text: useAnimatedStyle(() => ({
      fontSize: scale.value * VerseStyleValues.text.fontSize,
      lineHeight: scale.value * VerseStyleValues.text.lineHeight,
    })),
  };

  const styleForVerseType = (type: VerseType) => {
    switch (type) {
      case VerseType.Verse:
        return animatedStyle.titleLarge;
      default:
        return styles.titleNoSelection;
    }
  };

  const specificStyleForTitle = (verse: Verse, isSelected: boolean) => {
    if (selectedVerses.length === 0) {
      return Settings.coloredVerseTitles ? styles.titleColoredNoSelection : styles.titleNoSelection;
    } else if (isSelected) {
      return Settings.coloredVerseTitles ? styles.titleColoredSelected : styles.titleSelected;
    }
    return Settings.coloredVerseTitles ? styles.titleColoredNotSelected : styles.titleNotSelected;
  };

  const createHighlightedTextComponent = (text: string, index: number) => (
    <AnimatedSafeText key={index} style={[styles.textHighlighted, highlightAnimatedStyle]}>
      {text}
    </AnimatedSafeText>
  );

  const notifyVerseOffsets = (containerY: number) => {
    if (!onVerseOffset) return;
    verses.forEach((verse) => {
      const relY = relativeOffsetsRef.current.get(verse.index);
      if (relY !== undefined) {
        onVerseOffset(verse, containerY + relY);
      }
    });
  };

  const handleContainerLayout = (e: LayoutChangeEvent) => {
    const newY = e.nativeEvent.layout.y;
    const yChanged = containerYRef.current !== newY;
    containerYRef.current = newY;
    onLayout?.(e);

    if (yChanged && relativeOffsetsRef.current.size > 0) {
      notifyVerseOffsets(newY);
    }
  };

  const handleVerseLayout = (verse: Verse, e: LayoutChangeEvent) => {
    const relY = e.nativeEvent.layout.y;
    relativeOffsetsRef.current.set(verse.index, relY);
    onVerseOffset?.(verse, containerYRef.current + relY);
  };

  const renderVerseBody = (verse: Verse, isSelected: boolean, displayName: string, isFreeSelect: boolean) => {
    const contentNode = highlightText == null
      ? verse.content
      : renderTextWithCustomReplacements(
        verse.content,
        highlightText,
        createHighlightedTextComponent
      );

    if (isFreeSelect) {
      return (
        <AnimatedSafeText selectable={true} textBreakStrategy="balanced">
          {displayName.length === 0 ? null : (
            <AnimatedSafeText
              style={[
                styles.title,
                specificStyleForTitle(verse, isSelected),
                animatedStyle.title,
                styleForVerseType(getVerseType(verse))
              ]}
            >
              {displayName + "\n"}
            </AnimatedSafeText>
          )}
          <AnimatedSafeText style={[styles.text, animatedStyle.text]}>
            {contentNode}
          </AnimatedSafeText>
        </AnimatedSafeText>
      );
    }

    return (
      <>
        {displayName.length === 0 ? null : (
          <AnimatedSafeText
            style={[
              styles.title,
              specificStyleForTitle(verse, isSelected),
              animatedStyle.title,
              styleForVerseType(getVerseType(verse))
            ]}
          >
            {displayName}
          </AnimatedSafeText>
        )}
        <AnimatedSafeText
          style={[styles.text, animatedStyle.text]}
          textBreakStrategy="balanced"
        >
          {contentNode}
        </AnimatedSafeText>
      </>
    );
  };

  return (
    <Animated.View style={styles.container} onLayout={handleContainerLayout}>
      {verses.map((verse) => {
        const isSelected = isVerseInList(selectedVerses, verse);
        const displayName = SongProcessor.verseShortName(verse);
        const isFreeSelect = freeSelectVerseId === verse.id;
        const isCopySelected = isMultiSelectMode && Boolean(selectedCopyVerseIds?.has(verse.id));
        const highlightBoxStyle = (isFreeSelect || isCopySelected) ? styles.verseHighlightBox : undefined;

        return (
          <Animated.View
            key={verse.id.toString()}
            style={animatedStyle.verseContainer}
            onLayout={(e) => handleVerseLayout(verse, e)}
          >
            {isFreeSelect ? (
              <View style={[styles.verseBox, highlightBoxStyle]}>
                {renderVerseBody(verse, isSelected, displayName, true)}
              </View>
            ) : (
              <Pressable
                style={[styles.verseBox, highlightBoxStyle]}
                disabled={!Settings.enableTextSelection && !isMultiSelectMode}
                onLongPress={(e) => onVerseLongPress?.(verse, e)}
                onPress={() => onVersePress?.(verse)}
              >
                {renderVerseBody(verse, isSelected, displayName, false)}
              </Pressable>
            )}
          </Animated.View>
        );
      })}
    </Animated.View>
  );
};

export default memo(SongTextVerses);

const createStyles = ({ colors, fontFamily, isDark, isEink }: ThemeContextProps) => StyleSheet.create({
  container: {},
  verseBox: {
    paddingVertical: 4,
    paddingHorizontal: 8,
    marginHorizontal: -8,
    borderRadius: 6,
    borderLeftWidth: isEink ? 4 : 3,
    borderLeftColor: "transparent",
  },
  verseHighlightBox: {
    borderLeftColor: colors.primary.default,
    backgroundColor: isDark ? "rgba(30, 144, 255, 0.16)" : (isEink ? "transparent" : "rgba(30, 144, 255, 0.1)"),
  },
  title: {
    color: colors.verseTitle,
    textTransform: "lowercase",
    fontFamily: fontFamily.sansSerifLight,
    fontStyle: "italic"
  },

  titleNotSelected: {},
  titleSelected: {
    fontWeight: "bold"
  },
  titleNoSelection: {},

  titleColoredNotSelected: {
    fontStyle: "normal"
  },
  titleColoredSelected: {
    fontStyle: "normal",
    color: colors.primary.default,
    fontWeight: "bold"
  },
  titleColoredNoSelection: {
    fontStyle: "normal",
    color: colors.primary.default
  },

  text: {
    color: colors.text.default,
  },
  textHighlighted: {
    color: colors.text.highlighted.foreground,
    backgroundColor: colors.text.highlighted.background
  }
});
