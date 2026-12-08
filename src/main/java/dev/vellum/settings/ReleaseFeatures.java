package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import java.util.List;
import java.util.Set;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.2.0";
    private static final Set<ChatCopyOption> SETTINGS = Set.of(ChatCopyOption.COPY_SINGLE_LINE);
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.fiesta", "screen.vellum.release.skyblock_level", "screen.vellum.release.sven",
            "screen.vellum.release.mob_previews", "screen.vellum.release.forge_layout",
            "screen.vellum.release.mob_tracker", "screen.vellum.release.mob_drop_tables",
            "screen.vellum.release.mob_preview_recovery", "screen.vellum.release.slayer_drop_commands");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return version.equals(CURRENT_RELEASE) && SETTINGS.contains(option);
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
