package dev.skyblockcompanion.chatcopy;

import dev.skyblockcompanion.settings.IntegerSettings;

public enum ChatCopyOption implements IntegerSettings.Option {
    CTRL_CLICK_COPY;

    public int min() {
        return 0;
    }

    public int max() {
        return 1;
    }

    public int defaultValue() {
        return 1;
    }
}
