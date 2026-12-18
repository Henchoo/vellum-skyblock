package dev.vellum.dungeonextras.dungeons;

import java.util.regex.Pattern;

public record DungeonRngMeter(String item, String floor) {
    private static final Pattern LEGACY_FORMATTING = Pattern.compile("§[0-9a-fk-or]", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOTICE = Pattern.compile(
            "RNG METER! Reselected the (.+?) for Catacombs - Floor ([1-7])( \\(Master Mode\\))?!"
                    + "(?: CLICK HERE to select a new drop!)?");

    public static DungeonRngMeter parse(String message) {
        String text = LEGACY_FORMATTING.matcher(message).replaceAll("").strip();
        var match = NOTICE.matcher(text);
        if (!match.matches()) return null;
        String mode = match.group(3) == null ? "F" : "M";
        return new DungeonRngMeter(match.group(1), mode + match.group(2));
    }
}
