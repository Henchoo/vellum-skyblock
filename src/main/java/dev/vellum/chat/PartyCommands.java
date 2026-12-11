package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;

import java.util.Locale;
import java.util.OptionalInt;
import java.util.function.Supplier;

public final class PartyCommands {
    private static final String REPLY_PREFIX = "[Vellum] ";

    private PartyCommands() {}

    public static String formatReply(String message) {
        return message.startsWith(REPLY_PREFIX) ? message : REPLY_PREFIX + message;
    }

    public static String reply(String message, String version, Supplier<OptionalInt> accessoryPower) {
        return switch (ChatChannel.partyMessage(message).strip().toLowerCase(Locale.ROOT)) {
            case "!vellum" -> "[Vellum] Version " + version;
            case "!mp" -> magicalPowerReply(accessoryPower.get());
            case "!vhelp" -> "[Vellum] !vhelp, !vellum, !level, !mp, !glossy, !minerals, "
                    + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.";
            default -> "";
        };
    }

    private static String magicalPowerReply(OptionalInt power) {
        return REPLY_PREFIX + "Magical Power: " + (power.isPresent() ? power.getAsInt()
                : "unavailable (enable the Accessory Bag tab widget or open your Accessory Bag)");
    }
}
