package dev.celestia.chat;

import dev.celestia.chattabs.ChatChannel;

import java.util.Locale;

public final class PartyCommands {
    private PartyCommands() {}

    public static String reply(String message, String version) {
        return switch (ChatChannel.partyMessage(message).strip().toLowerCase(Locale.ROOT)) {
            case "!celestia" -> "[Celestia] Version " + version;
            case "!chelp" -> "[Celestia] !chelp, !celestia, !level, !glossy, !minerals, "
                    + "!<Slayer drop> (!warden, !judge, !overflux).";
            default -> "";
        };
    }
}
