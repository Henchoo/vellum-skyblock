package dev.vellum.settings;

import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.2";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.party_version",
            "screen.vellum.release.party_help",
            "screen.vellum.release.slayer_drop_commands",
            "screen.vellum.release.mob_tracker_removed");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return false;
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
