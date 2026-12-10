package dev.vellum.settings;

import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.15";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.slayer_first_drop",
            "screen.vellum.release.slayer_party_totals",
            "screen.vellum.release.slayer_single_drop_rates",
            "screen.vellum.release.party_rejoin",
            "screen.vellum.release.slayer_emblem_totals",
            "screen.vellum.release.slayer_stack_units",
            "screen.vellum.release.slayer_short_replies");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return false;
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
