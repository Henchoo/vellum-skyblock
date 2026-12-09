package dev.celestia.settings;

import java.util.List;

final class ReleaseFeatures {
    private static final String CURRENT_RELEASE = "0.3.6";
    private static final List<String> HIGHLIGHTS = List.of(
            "screen.celestia.release.rename",
            "screen.celestia.release.forge_background");

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return false;
    }

    static List<String> highlights(String version) {
        return version.equals(CURRENT_RELEASE) ? HIGHLIGHTS : List.of();
    }
}
