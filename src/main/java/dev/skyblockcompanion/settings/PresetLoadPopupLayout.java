package dev.skyblockcompanion.settings;

record PresetLoadPopupLayout(int lineHeight, int messageLineCount) {
    static final int PADDING = 8;
    static final int BUTTON_HEIGHT = 20;
    private static final int TITLE_GAP = 3;
    private static final int BUTTON_GAP = 8;

    int titleY() {
        return PADDING;
    }

    int messageLineY(int lineIndex) {
        return titleY() + lineHeight + TITLE_GAP + lineIndex * lineHeight;
    }

    int buttonsY() {
        return messageLineY(messageLineCount) + BUTTON_GAP;
    }

    int height() {
        return buttonsY() + BUTTON_HEIGHT + PADDING;
    }
}
