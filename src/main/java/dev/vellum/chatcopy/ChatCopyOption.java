package dev.vellum.chatcopy;

import dev.vellum.client.VellumClient;
import dev.vellum.settings.IntegerSettings;
import java.util.List;
import java.util.Map;

public enum ChatCopyOption implements IntegerSettings.Option {
    CTRL_CLICK_COPY, // Retain the persisted setting key for chat copying.
    COPY_SINGLE_LINE,
    CLOCK_TIME,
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
    ENCHANTMENT_UPGRADES,
    CHAT_ARCHIVE(0, 1, 1),
    ACTIVE_PET_HIGHLIGHT(0, 1, 1),
    PET_HIGHLIGHT_COLOR(0, 0xFFFFFF, 0x65E0A6),
    PET_HIGHLIGHT_ALPHA(0, 0xFF, 0xFF),
    PARTY_COMMANDS(0, 1, 1),
    PARTY_HELP(0, 1, 1),
    PARTY_VERSION(0, 1, 1),
    PARTY_SLEEP(0, 1, 1),
    PARTY_REJOIN(0, 1, 1),
    PARTY_LEVEL(0, 1, 1),
    PARTY_MAGICAL_POWER(0, 1, 1),
    PARTY_FIESTA(0, 1, 1), // Legacy preset and settings key.
    PARTY_SLAYER(0, 1, 1),
    PARTY_GLOSSY(0, 1, 1),
    PARTY_MINERALS(0, 1, 1),
    POSITIONAL_MESSAGES;

    public static final List<ChatCopyOption> PARTY_REPLIES = List.of(PARTY_HELP, PARTY_VERSION, PARTY_SLEEP,
            PARTY_REJOIN, PARTY_LEVEL, PARTY_MAGICAL_POWER, PARTY_FIESTA, PARTY_SLAYER, PARTY_GLOSSY, PARTY_MINERALS);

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

    public static int petHighlightArgb() {
        return PET_HIGHLIGHT_ALPHA.value() << 24 | PET_HIGHLIGHT_COLOR.value();
    }

    public static Map<ChatCopyOption, ChatCopyOption> previousOptions() {
        return Map.of(SLOT_BINDING, SLOT_LOCKING, ENCHANTMENT_UPGRADES, MISSING_ENCHANTS,
                PARTY_GLOSSY, PARTY_FIESTA, PARTY_MINERALS, PARTY_FIESTA);
    }

    public boolean enabled() {
        return value() == 1 && switch (this) {
            case CTRL_CLICK_COPY, SEARCH, COMPACT_DUPLICATES, TABS -> CHAT.value() == 1;
            case COPY_SINGLE_LINE -> CTRL_CLICK_COPY.enabled();
            case GLOWING_DRAGONS, DRAGON_AIM_WAYPOINTS, ARROW_STACK_WAYPOINTS, POSITIONAL_MESSAGES -> DUNGEONS.value() == 1;
            case ENCHANTS_REQUIRE_SHIFT -> MISSING_ENCHANTS.enabled() || ENCHANTMENT_UPGRADES.enabled();
            case PARTY_HELP, PARTY_VERSION, PARTY_SLEEP, PARTY_REJOIN, PARTY_LEVEL, PARTY_MAGICAL_POWER,
                    PARTY_GLOSSY, PARTY_MINERALS, PARTY_SLAYER -> PARTY_COMMANDS.value() == 1;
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
