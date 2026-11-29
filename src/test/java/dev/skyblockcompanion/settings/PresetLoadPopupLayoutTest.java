package dev.skyblockcompanion.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PresetLoadPopupLayoutTest {
    @Test
    void leavesAtLeastEightPixelsBetweenWarningAndButtonsAfterWrapping() {
        int lineHeight = 9;
        for (int lineCount : new int[]{1, 2, 4}) {
            var layout = new PresetLoadPopupLayout(lineHeight, lineCount);
            int messageBottom = layout.messageLineY(lineCount - 1) + lineHeight;
            int gap = layout.buttonsY() - messageBottom;
            assertTrue(gap >= 8, "Expected at least 8 pixels above the buttons for "
                    + lineCount + " warning lines, got " + gap);
        }
    }
}
