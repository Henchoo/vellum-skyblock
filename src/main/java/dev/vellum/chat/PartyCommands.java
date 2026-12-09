package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;

import java.util.Locale;

public final class PartyCommands {
    private PartyCommands() {}

    public static String reply(String message, String version) {
        return switch (ChatChannel.partyMessage(message).strip().toLowerCase(Locale.ROOT)) {
            case "!vellum" -> "[Vellum] Version " + version;
            case "!vhelp" -> "[Vellum] !vhelp, !vellum, !level, !glossy, !minerals, "
                    + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.";
            default -> "";
        };
    }
}
