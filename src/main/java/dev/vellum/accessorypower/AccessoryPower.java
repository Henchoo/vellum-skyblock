package dev.vellum.accessorypower;

import java.util.OptionalInt;
import java.util.regex.Pattern;

public final class AccessoryPower {
    public record Reading(int value, String source) {}

    private static final String POWER_LABEL = "(?:Accessory|Magical) Power";
    private static final String POWER_NUMBER = "(?<power>\\d{1,3}(?:,\\d{3}){1,2}|\\d{1,9})";
    private static final Pattern BAG_TITLE = Pattern.compile(
            "(?:\\(\\d+/\\d+\\) )?Accessory Bag|Accessory Bag \\(\\d+/\\d+\\)");
    private static final Pattern MAXWELL_TITLE = Pattern.compile("(?:\\(\\d+/\\d+\\) )?Accessory Bag Thaumaturgy");
    private static final Pattern TOTAL = Pattern.compile(
            "(?:Your |Total )?" + POWER_LABEL + ":\\s*(?:[\\p{Co}\\p{S}]\\s*)?" + POWER_NUMBER);
    private static final Pattern BREAKDOWN = Pattern.compile("Total: " + POWER_NUMBER + " " + POWER_LABEL);

    private AccessoryPower() {}

    public static boolean isBag(String title) {
        return BAG_TITLE.matcher(title).matches();
    }

    public static boolean isMaxwellMenu(String title) {
        return MAXWELL_TITLE.matcher(title).matches();
    }

    public static OptionalInt fromSummary(String line) {
        String summary = line.strip();
        var match = TOTAL.matcher(summary);
        if (!match.matches()) match = BREAKDOWN.matcher(summary);
        if (!match.matches()) return OptionalInt.empty();
        return OptionalInt.of(Integer.parseInt(match.group("power").replace(",", "")));
    }
}
