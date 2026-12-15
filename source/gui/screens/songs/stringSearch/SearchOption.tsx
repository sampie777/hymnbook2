import React from "react";
import { ThemeContextProps, useTheme } from "../../../components/providers/ThemeProvider";
import { StyleSheet, TouchableOpacity } from "react-native";
import SafeText from "../../../components/SafeText.tsx";

interface Props {
  title: string;
  active?: boolean;

  onPress?(): void;
}

const SearchOption: React.FC<Props> = ({ title, active, onPress }) => {
  const styles = createStyles(useTheme());

  return <TouchableOpacity style={[styles.container, (active ? styles.containerActive : {})]}
                           onPress={onPress}
                           hitSlop={{ top: 13, bottom: 13, }}>
    <SafeText style={[styles.title, (active ? styles.titleActive : {})]}
          importantForAccessibility={"auto"}>
      {title}
    </SafeText>
  </TouchableOpacity>;
};

const createStyles = ({ isEink, colors }: ThemeContextProps) => StyleSheet.create({
  container: {
    backgroundColor: colors.surface1,
    borderColor: colors.border.default,
    borderWidth: isEink ? 1 : 0,
    borderRadius: 50,
    marginHorizontal: 5,
    paddingHorizontal: 22,
    paddingVertical: 7,
  },
  containerActive: {
    backgroundColor: colors.primary.variant,
    borderColor: colors.primary.variant,
  },
  title: {
    color: colors.text.default,
  },
  titleActive: {
    color: colors.onPrimary
  }
});

export default SearchOption;
