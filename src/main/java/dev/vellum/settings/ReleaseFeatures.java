package dev.vellum.settings;

import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.19";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.party_mp",
            "screen.vellum.release.party_sleep",
            "screen.vellum.release.party_rejoin",
            "screen.vellum.release.party_roster",
            "screen.vellum.release.rei_special_pets",
            "screen.vellum.release.active_pet");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return false;
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
