package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;

public final class PartyHelp {
    private PartyHelp() {}

    public static String reply(String message) {
        if (!ChatChannel.partyMessage(message).strip().equalsIgnoreCase("!vhelp")) return "";
        return "[Vellum] !vhelp (help), !level (SkyBlock level), !glossy, !mineral / !minerals, "
                + "and !<Slayer drop> (e.g. !warden, !heart, !core).";
    }
}
