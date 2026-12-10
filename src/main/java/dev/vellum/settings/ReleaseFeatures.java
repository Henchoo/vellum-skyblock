package dev.vellum.settings;

import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.11";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.slayer_manual_drops",
            "screen.vellum.release.slayer_rate_history");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return false;
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
