import React from "react";
import { describe, expect, it, jest } from "@jest/globals";
import { Image, Modal, TouchableOpacity } from "react-native";
import TestRenderer, { act } from "react-test-renderer";
import config from "../../../../source/config";
import ConfirmationModal from "../../../../source/gui/components/popups/ConfirmationModal";
import ShareAppModal from "../../../../source/gui/components/popups/ShareAppModal";
import ThemeProvider from "../../../../source/gui/components/providers/ThemeProvider";

jest.mock("realm", () => {
  const MockRealm = {
    open: jest.fn(),
  };
  return {
    __esModule: true,
    default: MockRealm,
    Object: class {},
  };
});

const renderModal = (
  isOpen: boolean,
  onClose: () => void,
  onShare: () => void,
) => {
  let renderer!: TestRenderer.ReactTestRenderer;
  act(() => {
    renderer = TestRenderer.create(
      <ThemeProvider>
        <ShareAppModal isOpen={isOpen} onClose={onClose} onShare={onShare} />
      </ThemeProvider>,
    );
  });
  return renderer;
};

describe("ShareAppModal", () => {
  it("renders the homepage QR code and URL when open", () => {
    const renderer = renderModal(true, jest.fn(), jest.fn());
    const modal = renderer.root.findByType(Modal);
    expect(modal.props.visible).toBe(true);

    const qrImage = renderer.root.findByType(Image);
    expect(qrImage.props.accessibilityLabel).toBe(
      `QR code for ${config.homepage}`,
    );
    expect(qrImage.props.source).toBeTruthy();

    const json = JSON.stringify(renderer.toJSON());
    expect(json).toContain(config.homepage);

    act(() => {
      renderer.unmount();
    });
  });

  it("hides the modal when closed", () => {
    const renderer = renderModal(false, jest.fn(), jest.fn());
    const modal = renderer.root.findByType(Modal);
    expect(modal.props.visible).toBe(false);

    act(() => {
      renderer.unmount();
    });
  });

  it("invokes onShare and onClose when the action buttons are pressed", () => {
    const onClose = jest.fn();
    const onShare = jest.fn();
    const renderer = renderModal(true, onClose, onShare);

    const confirmationModal = renderer.root.findByType(ConfirmationModal);
    expect(confirmationModal.props.title).toBe("Share app with friends");
    expect(confirmationModal.props.closeText).toBe("Close");
    expect(confirmationModal.props.confirmText).toBe("Share link");
    expect(confirmationModal.props.showCloseButton).toBe(true);

    const closeButton = renderer.root.findByType(TouchableOpacity);
    expect(closeButton.props.accessibilityLabel).toBe("Close popup");

    act(() => {
      closeButton.props.onPress();
    });
    expect(onClose).toHaveBeenCalledTimes(1);

    act(() => {
      confirmationModal.props.onConfirm();
    });
    expect(onShare).toHaveBeenCalledTimes(1);

    act(() => {
      renderer.unmount();
    });
  });
});
