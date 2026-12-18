package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.dungeons.PositionalMessages.Trigger;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.29";
    private static final String BLAZE_TEST = "screen.vellum_dungeon_extras.release.blaze_test";
    private static final String DUNGEON_RNG_METER = "screen.vellum_dungeon_extras.release.rng_meter";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.color_input",
            "screen.vellum.release.burrow_local",
            "screen.vellum.release.sbo_brain",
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
        if (!version.equals(CURRENT_RELEASE)) return List.of();
        var highlights = new ArrayList<>(HIGHLIGHTS);
        if (Language.getInstance().has(DUNGEON_RNG_METER)) highlights.add(DUNGEON_RNG_METER);
        if (Language.getInstance().has(BLAZE_TEST)) highlights.add(BLAZE_TEST);
        return List.copyOf(highlights);
    }
}
