package dev.skyblockcompanion.chatcopy;

import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.settings.IntegerSettings;

public enum ChatCopyOption implements IntegerSettings.Option {
    CTRL_CLICK_COPY, // Retain the persisted setting key for chat copying.
    CLOCK_TIME,
    SEARCH,
    PLAYER_SIZING,
    ITEM_ROTATION,
    ITEM_TRANSFORM,
    ITEM_SWING,
    CHAT,
    COMPACT_DUPLICATES,
    DUPLICATE_DISTANCE(1, 100, 10),
    DYNAMIC_POSITION;

    private final int min;
    private final int max;
    private final int defaultValue;

    ChatCopyOption() {
        this(0, 1, 1);
    }

    ChatCopyOption(int min, int max, int defaultValue) {
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
    }

    public int value() {
        return SkyBlockCompanionClient.chatCopySettings().get(this);
    }

    public boolean enabled() {
        return value() == 1 && switch (this) {
            case CTRL_CLICK_COPY, SEARCH, COMPACT_DUPLICATES, DYNAMIC_POSITION -> CHAT.value() == 1;
            default -> true;
        };
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public int defaultValue() {
        return defaultValue;
    }
}
