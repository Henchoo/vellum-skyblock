package dev.skyblockcompanion.chatcopy;

import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.settings.IntegerSettings;

public enum ChatCopyOption implements IntegerSettings.Option {
    CTRL_CLICK_COPY,
    SEARCH,
    PERSISTENT_HISTORY,
    COMPACT_DUPLICATES,
    SESSION_SEPARATORS,
    DYNAMIC_POSITION,
    PLAYER_NAME_FORMAT;

    public boolean enabled() {
        return SkyBlockCompanionClient.chatCopySettings().get(this) == 1;
    }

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
