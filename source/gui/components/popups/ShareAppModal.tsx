import React from "react";
import { Image, StyleSheet, View } from "react-native";
import config from "../../../config";
import { ThemeContextProps, useTheme } from "../providers/ThemeProvider";
import ConfirmationModal from "./ConfirmationModal";
import SafeText from "../SafeText.tsx";

interface ShareAppModalProps {
  isOpen: boolean;
  onClose: () => void;
  onShare: () => void;
}

const ShareAppModal: React.FC<ShareAppModalProps> = ({
  isOpen,
  onClose,
  onShare,
}) => {
  const styles = createStyles(useTheme());

  return (
    <ConfirmationModal
      isOpen={isOpen}
      title={"Share app with friends"}
      closeText={"Close"}
      confirmText={"Share link"}
      onClose={onClose}
      onConfirm={onShare}
      showCloseButton={true}>
      <View style={styles.popupContent}>
        <SafeText style={styles.contentText}>
          Scan this QR code to download the app:
        </SafeText>
        <View style={styles.qrCodeContainer}>
          <Image
            source={require("./share-qrcode.png")}
            style={styles.qrCode}
            resizeMode={"contain"}
            accessibilityLabel={`QR code for ${config.homepage}`}
          />
        </View>
        <SafeText style={styles.urlText} selectable={true}>
          {config.homepage}
        </SafeText>
      </View>
    </ConfirmationModal>
  );
};

export default ShareAppModal;

const createStyles = ({ colors }: ThemeContextProps) =>
  StyleSheet.create({
    popupContent: {
      alignItems: "center",
    },
    contentText: {
      paddingTop: 10,
      textAlign: "center",
      color: colors.text.default,
    },
    qrCodeContainer: {
      marginTop: 16,
      marginBottom: 12,
      padding: 12,
      backgroundColor: "#FFFFFF",
      borderRadius: 8,
    },
    qrCode: {
      width: 200,
      height: 200,
    },
    urlText: {
      fontSize: 12,
      textAlign: "center",
      color: colors.text.light,
    },
  });
