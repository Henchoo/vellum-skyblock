package dev.vellum.petmenu;

import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class PetMenu {
    private static final Pattern TITLE = Pattern.compile("(?:\\(\\d+/\\d+\\) )?Pets(?: \\(\\d+/\\d+\\))?");

    private PetMenu() {}

    public static boolean isPets(String title) {
        return TITLE.matcher(title.strip()).matches();
    }

    public static boolean isActive(Stream<String> lore) {
        return lore.anyMatch(line -> line.strip().equals("Click to despawn!"));
    }
}
