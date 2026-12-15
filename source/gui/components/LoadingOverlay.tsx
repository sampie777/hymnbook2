import React, { useEffect } from "react";
import { Platform, StyleSheet } from "react-native";
import Animated, { Easing, useAnimatedStyle, useSharedValue, withTiming } from "react-native-reanimated";
import { ThemeContextProps, useTheme } from "./providers/ThemeProvider";
import LoadingIndicator from "./LoadingIndicator";
import SafeText from "./SafeText.tsx";


interface Props {
  isVisible: boolean,
  text?: string | null,
  animate?: boolean,
}

const LoadingOverlay: React.FC<Props> =
  ({ isVisible, text, animate = false }) => {

    const styles = createStyles(useTheme());

    const animatedOpacity = useSharedValue(animate ? 0 : 1);
    const _animate = () => {
      if (!animate) {
        animatedOpacity.value = 1;
        return;
      }

      animatedOpacity.value = 0;
      animatedOpacity.value = withTiming(1, {
        duration: 2000,
        easing: Easing.inOut(Easing.ease)
      });
    };

    // Trigger animation when the overlay becomes visible
    useEffect(() => {
      if (isVisible) {
        _animate();
      }
    }, [isVisible, animate]);

    const animatedStyleContainer = useAnimatedStyle(() => ({
      opacity: animatedOpacity.value
    }));

    if (!isVisible) {
      return null;
    }

    if (text === undefined) {
      text = "Loading...";
    }

    return (
      <Animated.View style={[styles.container, animatedStyleContainer]}>
        <LoadingIndicator />
        {text === "" || text === null ? null : <SafeText style={styles.text}>{text}</SafeText>}
      </Animated.View>
    );
  };


export default LoadingOverlay;

const createStyles = ({ isDark, isEink, colors }: ThemeContextProps) => StyleSheet.create({
  container: {
    flex: 1,
    position: "absolute",
    backgroundColor: (isDark || isEink) ? colors.background : "#fffc",
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    justifyContent: "center",
    alignItems: "center",
    ...Platform.select({
      ios: { zIndex: 9 },
      android: { elevation: 9 },
    }),
  },
  text: {
    paddingTop: 10,
    fontSize: 16,
    color: colors.text.lighter,
    textAlign: "center"
  }
});
