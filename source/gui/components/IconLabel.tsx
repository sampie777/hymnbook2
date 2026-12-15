import React from "react";
import { ThemeContextProps, useTheme } from "./providers/ThemeProvider";
import { Image, ImageSourcePropType, ImageStyle, StyleProp, StyleSheet, View } from "react-native";
import SafeText from "./SafeText.tsx";

interface Props {
  text?: string;
  iconSource?: ImageSourcePropType;
  iconSize?: number;
  iconStyle?: StyleProp<ImageStyle>;
  textStyle?: StyleProp<ImageStyle>;
}

const IconLabel: React.FC<Props> = ({ text, iconSource, iconSize = 60, iconStyle, textStyle }) => {
  const styles = createStyles(useTheme(), iconSize);
  return <View style={styles.container}>
    <View style={styles.textContainer}>
      <SafeText style={[styles.text, textStyle]}
            importantForAccessibility={"auto"}>
        {text}
      </SafeText>
    </View>
    {iconSource == undefined ? null :
      <Image source={iconSource} style={[styles.icon, iconStyle]} />}
  </View>;
};

const createStyles = ({ isEink, colors }: ThemeContextProps, iconSize = 60) => StyleSheet.create({
  container: {
    flexDirection: "row-reverse",
    alignItems: "center"
  },
  icon: {
    height: iconSize,
    width: iconSize,
    backgroundColor: isEink ? colors.surface2 : "#d7dcfa",
    borderWidth: isEink ? 1 : 0,
    borderRadius: iconSize,
    borderColor: colors.primary.light,
    left: -(iconSize / 2)
  },
  textContainer: {
    backgroundColor: colors.primary.light,
    borderRadius: iconSize,
    paddingVertical: 15,
    paddingRight: 30,
    paddingLeft: iconSize + 15,
    left: (iconSize / 2)
  },
  text: {
    color: colors.onPrimary,
    fontWeight: "bold"
  }
});

export default IconLabel;
