package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;

public final class PartyHelp {
    private PartyHelp() {}

    public static String reply(String message) {
        if (!ChatChannel.partyMessage(message).strip().equalsIgnoreCase("!vhelp")) return "";
        return "[Vellum] Available party commands: !vhelp, !level, !glossy, !mineral, !minerals, "
                + "!<Slayer drop> (!warden, !heart, !judge, !overflux).";
    }
}
