package dev.vellum.settings;

import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.30";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.vellum.release.settings_glass",
            "screen.vellum.release.settings_groups",
            "screen.vellum.release.settings_favorites");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        // This release describes UI changes without highlighting individual settings.
        return false;
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
