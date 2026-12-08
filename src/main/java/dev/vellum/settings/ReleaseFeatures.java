package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import java.util.List;
import java.util.Set;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.1.1";
    private static final Set<ChatCopyOption> SETTINGS = Set.of(ChatCopyOption.GLOWING_DRAGONS,
            ChatCopyOption.DRAGON_AIM_WAYPOINTS, ChatCopyOption.ARROW_STACK_WAYPOINTS, ChatCopyOption.ALWAYS_NIGHT,
            ChatCopyOption.SLOT_LOCKING, ChatCopyOption.SLOT_BINDING, ChatCopyOption.MISSING_ENCHANTS,
            ChatCopyOption.ENCHANTMENT_UPGRADES, ChatCopyOption.ENCHANTS_REQUIRE_SHIFT,
            ChatCopyOption.SEARCH, ChatCopyOption.TABS, ChatCopyOption.CTRL_CLICK_COPY, ChatCopyOption.COPY_SINGLE_LINE,
            ChatCopyOption.CLOCK_TIME);
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.keybinds", "screen.vellum.release.slayer",
            "screen.vellum.release.fiesta", "screen.vellum.release.burrow", "screen.vellum.release.slot_unbind",
            "screen.vellum.release.skyblock_level", "screen.vellum.release.reloadrei",
            "screen.vellum.release.mob_previews", "screen.vellum.release.forge_layout",
            "screen.vellum.release.mob_tracker", "screen.vellum.release.mob_drop_tables",
            "screen.vellum.release.mob_preview_recovery");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return version.equals(CURRENT_RELEASE) && SETTINGS.contains(option);
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
