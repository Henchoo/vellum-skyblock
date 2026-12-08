package dev.vellum.chatcopy;

import dev.vellum.client.VellumClient;
import dev.vellum.settings.IntegerSettings;
import java.util.Map;

public enum ChatCopyOption implements IntegerSettings.Option {
    CTRL_CLICK_COPY, // Retain the persisted setting key for chat copying.
    COPY_SINGLE_LINE,
    CLOCK_TIME,
    SLAYER_KILL_TIME,
    SEARCH,
    PLAYER_SIZING,
    ITEM_ROTATION,
    ITEM_TRANSFORM,
    ITEM_SWING,
    CHAT,
    COMPACT_DUPLICATES,
    DUPLICATE_DISTANCE(1, 100, 10),
    TABS,
    DUNGEONS,
    GLOWING_DRAGONS,
    DRAGON_AIM_WAYPOINTS,
    ARROW_STACK_WAYPOINTS,
    ALWAYS_NIGHT,
    SLOT_LOCKING,
    MISSING_ENCHANTS,
    ENCHANTS_REQUIRE_SHIFT,
    SLOT_BINDING,
    ENCHANTMENT_UPGRADES;

    private final int min;
    private final int max;
    private final int defaultValue;

    ChatCopyOption() {
        this(0, 1, 0);
    }

    ChatCopyOption(int min, int max, int defaultValue) {
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
    }

    public int value() {
        return VellumClient.chatCopySettings().get(this);
    }

    public static Map<ChatCopyOption, ChatCopyOption> previousOptions() {
        return Map.of(SLOT_BINDING, SLOT_LOCKING, ENCHANTMENT_UPGRADES, MISSING_ENCHANTS);
    }

    public boolean enabled() {
        return value() == 1 && switch (this) {
            case CTRL_CLICK_COPY, SEARCH, COMPACT_DUPLICATES, TABS, SLAYER_KILL_TIME -> CHAT.value() == 1;
            case COPY_SINGLE_LINE -> CTRL_CLICK_COPY.enabled();
            case GLOWING_DRAGONS, DRAGON_AIM_WAYPOINTS, ARROW_STACK_WAYPOINTS -> DUNGEONS.value() == 1;
            case ENCHANTS_REQUIRE_SHIFT -> MISSING_ENCHANTS.enabled() || ENCHANTMENT_UPGRADES.enabled();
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
