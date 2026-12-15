package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.dungeons.PositionalMessages.Trigger;
import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.19";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.party_mp",
            "screen.vellum.release.party_sleep",
            "screen.vellum.release.party_rejoin",
            "screen.vellum.release.party_roster",
            "screen.vellum.release.rei_special_pets",
            "screen.vellum.release.active_pet",
            "screen.vellum.release.enchantment_sources",
            "screen.vellum.release.party_dropdowns",
            "screen.vellum.release.slayer_early_drops",
            "screen.vellum.release.positional_message_toggles",
            "screen.vellum.release.positional_boss_detection",
            "screen.vellum.release.positional_all_spots",
            "screen.vellum.release.positional_preview");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        if (!version.equals(CURRENT_RELEASE)) return false;
        if (option instanceof Trigger) return true;
        if (!(option instanceof ChatCopyOption setting)) return false;
        return switch (setting) {
            case ACTIVE_PET_HIGHLIGHT, PET_HIGHLIGHT_COLOR, CHAT_ARCHIVE, PARTY_COMMANDS, PARTY_HELP, PARTY_VERSION, PARTY_SLEEP,
                    PARTY_REJOIN, PARTY_LEVEL, PARTY_MAGICAL_POWER, PARTY_GLOSSY, PARTY_MINERALS, PARTY_SLAYER,
                    POSITIONAL_MESSAGES -> true;
            default -> false;
        };
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
