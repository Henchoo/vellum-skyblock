package dev.vellum.chat;

import dev.vellum.accessorypower.AccessoryPower;
import dev.vellum.chattabs.ChatChannel;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;

public final class PartyCommands {
    private static final String REPLY_PREFIX = "[Vellum] ";
    private static final String RANKED_PLAYER = "(?:\\[[^\\]\\r\\n]+] +)*[A-Za-z0-9_]{1,16}";
    private static final Pattern LEGACY_FORMAT = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern PARTY_CHANGED = Pattern.compile(
            "You (?:left the party|have been kicked from the party|(?:have )?joined " + RANKED_PLAYER + "'s party)\\."
                    + "|(?:The party was disbanded because all invites expired|"
                    + RANKED_PLAYER + " has disbanded the party)[.!]");
    private static final List<String> SLEEP_REPLIES = List.of(
            "Good night. A Voidgloom is checking under its bed for you.",
            "Your minions have the night shift. The cobblestone can wait.",
            "Bedtime forecast: 100% chance of pillows. No Magic Find required.",
            "The Dungeon Guide says there are eight hours of secrets in this room.",
            "The Bazaar has filled your order for eight hours of sleep.",
            "Recombobulator applied. Your pillow is now LEGENDARY.",
            "May your alarm have the drop rate of a Judgement Core.",
            "You have discovered a fairy soul. It was under your pillow the whole time.",
            "S+ bedtime run. All pillows found, zero deaths, one suspiciously loud snore.",
            "Mort locked the dungeon. He knows what 'one more run' means.",
            "A Lost Adventurer found your blanket and refuses to give it back.",
            "Your RNG Meter has selected a full night's sleep.",
            "You hear the Atoned Horror outside. Even it knows to knock after ten.",
            "A Sven Packmaster curled up at the foot of your bed. The pups want breakfast at six.",
            "The Dwarven Mines called. Apparently 'just one more commission' was three commissions ago.",
            "The Glossy Gemstone on your nightstand is now a very expensive night-light.",
            "Jerry says good night. The other Jerry says he'll tell you again in five minutes.",
            "The Auction House rejected your bid for five more minutes. Someone put in six.",
            "A Sea Emperor took the bait. It was your last excuse to stay up.");
    private PartyCommands() {}

    public static String formatReply(String message) {
        return message.startsWith(REPLY_PREFIX) ? message : REPLY_PREFIX + message;
    }

    public static String reply(String message, String version) {
        return reply(message, version, ThreadLocalRandom.current()::nextInt);
    }

    static String reply(String message, String version, IntUnaryOperator chooseSleepReply) {
        return switch (ChatChannel.partyMessage(message).strip().toLowerCase(Locale.ROOT)) {
            case "!vellum" -> "[Vellum] Version " + version;
            case "!sleep" -> formatReply(SLEEP_REPLIES.get(chooseSleepReply.applyAsInt(SLEEP_REPLIES.size())));
            case "!vhelp" -> "[Vellum] !vhelp, !vellum, !level, !mp, !sleep, !glossy, !minerals, "
                    + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.";
            default -> "";
        };
    }

    public static boolean requestsMagicalPower(String message) {
        return ChatChannel.partyMessage(message).strip().equalsIgnoreCase("!mp");
    }

    public static boolean changesParty(String message) {
        return LEGACY_FORMAT.matcher(message).replaceAll("").lines().map(String::strip)
                .anyMatch(line -> PARTY_CHANGED.matcher(line).matches());
    }

    public static String profilePowerReply(int best) {
        return formatReply("Magical Power: " + best);
    }

    public static String magicalPowerReply(Optional<AccessoryPower.Reading> power) {
        String reading = power.map(value -> value.value() + " - " + value.source())
                .orElse("unavailable (open the Accessory Bag or Maxwell's menu)");
        return formatReply("Magical Power: " + reading);
    }
}
