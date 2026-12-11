package dev.vellum.accessorypower;

import java.util.OptionalInt;
import java.util.regex.Pattern;

public final class AccessoryPower {
    private static final Pattern BAG_TITLE = Pattern.compile(
            "(?:\\(\\d+/\\d+\\) )?Accessory Bag|Accessory Bag \\(\\d+/\\d+\\)");
    private static final Pattern TOTAL = Pattern.compile(
            "(?:Your |Total )?(?:Accessory|Magical) Power:\\s*(?:[\\p{Co}\\p{S}]\\s*)?"
                    + "(\\d{1,3}(?:,\\d{3}){1,2}|\\d{1,9})");

    private AccessoryPower() {}

    public static boolean isBag(String title) {
        return BAG_TITLE.matcher(title).matches();
    }

    public static OptionalInt fromSummary(String line) {
        var match = TOTAL.matcher(line.strip());
        if (!match.matches()) return OptionalInt.empty();
        return OptionalInt.of(Integer.parseInt(match.group(1).replace(",", "")));
    }
}
