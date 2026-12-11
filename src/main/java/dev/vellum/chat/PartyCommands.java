package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;

import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.function.Supplier;

public final class PartyCommands {
    private static final String REPLY_PREFIX = "[Vellum] ";
    private static final List<String> SLEEP_REPLIES = List.of(
            "Good night. A Voidgloom is checking under its bed for you.",
            "Your minions have the night shift. The cobblestone can wait.",
            "Bedtime forecast: 100% chance of pillows. No Magic Find required.",
            "The Dungeon Guide says there are eight hours of secrets in this room.",
            "The Bazaar has filled your order for eight hours of sleep.",
            "Recombobulator applied. Your pillow is now LEGENDARY.",
            "May your alarm have the drop rate of a Judgement Core.",
            "You have discovered a fairy soul. It was under your pillow the whole time.");
    private static int nextSleepReply;

    private PartyCommands() {}

    public static String formatReply(String message) {
        return message.startsWith(REPLY_PREFIX) ? message : REPLY_PREFIX + message;
    }

    public static String reply(String message, String version, Supplier<OptionalInt> accessoryPower) {
        return switch (ChatChannel.partyMessage(message).strip().toLowerCase(Locale.ROOT)) {
            case "!vellum" -> "[Vellum] Version " + version;
            case "!mp" -> magicalPowerReply(accessoryPower.get());
            case "!sleep" -> sleepReply();
            case "!vhelp" -> "[Vellum] !vhelp, !vellum, !level, !mp, !sleep, !glossy, !minerals, "
                    + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.";
            default -> "";
        };
    }

    private static String sleepReply() {
        String reply = SLEEP_REPLIES.get(nextSleepReply);
        nextSleepReply = (nextSleepReply + 1) % SLEEP_REPLIES.size();
        return formatReply(reply);
    }

    private static String magicalPowerReply(OptionalInt power) {
        return REPLY_PREFIX + "Magical Power: " + (power.isPresent() ? power.getAsInt()
                : "unavailable (enable the Accessory Bag tab widget or open your Accessory Bag)");
    }
}
