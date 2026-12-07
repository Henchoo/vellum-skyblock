package dev.vellum.skyblocklevel;

import dev.vellum.chattabs.ChatChannel;
import java.util.Optional;
import java.util.regex.Pattern;

public record SkyBlockLevel(int level, int xp) {
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern WIDGET = Pattern.compile(
            "SB Level: \\[(\\d{1,9})]\\s+(\\d{1,2})(?!\\d)");

    public static boolean requested(String chat, String username) {
        return ChatChannel.ownPartyMessage(chat, username).strip().equalsIgnoreCase("!level");
    }

    public static Optional<SkyBlockLevel> fromTabLine(String line) {
        var match = WIDGET.matcher(FORMATTING.matcher(line).replaceAll("").strip());
        if (!match.lookingAt()) return Optional.empty();
        return Optional.of(new SkyBlockLevel(Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2))));
    }

    public String partyReply() {
        return "[Vellum] Skyblock Level: " + level + " (" + xp + "/100)";
    }
}
