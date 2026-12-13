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
    private static final Pattern TARGETED_SLEEP = Pattern.compile("(?i)!sleep\\h+(.+)");
    private static final Pattern PARTY_CHANGED = Pattern.compile(
            "You (?:left the party|have been kicked from the party|(?:have )?joined " + RANKED_PLAYER + "'s party)\\."
                    + "|(?:The party was disbanded because all invites expired|"
                    + RANKED_PLAYER + " has disbanded the party)[.!]");
    private static final List<String> SLEEP_REPLIES = List.of(
            "Good night to whoever is logging off. The minions have the night shift.",
            "If you're still saying 'one more run,' Mort says it's time for bed.",
            "Good night, party. May the morning alarm have the drop rate of a Judgement Core.",
            "The Dungeon Guide says the last secret is under a pillow. Go check.",
            "Someone in this party has a Bazaar order ready for eight hours of sleep.",
            "Good night to the first one out. Legendary pillow privileges have been granted.",
            "If the sun is about to come up, the next commission can wait.",
            "Fairy Soul found under the pillow. Claim it in the morning.",
            "Good night to the party's first S+ sleeper. The rest of us can still make the podium.",
            "Mort says 'one more run' can be tomorrow's first run. Good night.",
            "The Lost Adventurer returned the blanket. That's your cue to log off.",
            "The party's RNG Meter just hit 100% for bedtime. Somebody claim it.",
            "Good night, party. Even the Atoned Horror can wait until morning.",
            "The Sven pups are already asleep. Night to anyone following their lead.",
            "The Dwarven Mines will still be there tomorrow. Go get some rest.",
            "Night to whoever is heading to bed. Leave a Glossy Gemstone on as a night-light.",
            "Jerry says good night to whoever is calling it. The other Jerry says go to bed, too.",
            "The Auction House rejected the party's bid for five more minutes. Bedtime.",
            "Good night to whoever is tapping out. The next Sea Emperor is tomorrow's problem.");

    private static final List<String> TARGETED_SLEEP_REPLIES = List.of(
            "RARE DROP! %s found a Legendary Pillow. Right-click to claim eight hours of sleep.",
            "DUNGEON COMPLETE! %s earned S+ and unlocked the right to log off.",
            "BID ACCEPTED! %s won eight hours of sleep for exactly zero coins.",
            "QUEST STARTED! %s must find the bed before saying 'one more run' again.",
            "RNG METER FULL! %s's next guaranteed drop is a full night's sleep.",
            "FORGE COMPLETE! %s's blanket is ready. Collect it before the next commission.",
            "PARTY FINDER: %s joined Bedtime (1/1). No requirements. Good night!",
            "JERRY DELIVERY! %s has a pillow waiting on the island. Pick it up and call it a night.");
    private PartyCommands() {}

    public static String formatReply(String message) {
        return message.startsWith(REPLY_PREFIX) ? message : REPLY_PREFIX + message;
    }

    public static String reply(String message, String version) {
        return reply(message, version, ThreadLocalRandom.current()::nextInt);
    }

    static String reply(String message, String version, IntUnaryOperator chooseSleepReply) {
        String command = ChatChannel.partyMessage(message).strip();
        return switch (command.toLowerCase(Locale.ROOT)) {
            case "!vellum" -> "[Vellum] Version " + version;
            case "!sleep" -> formatReply(SLEEP_REPLIES.get(chooseSleepReply.applyAsInt(SLEEP_REPLIES.size())));
            case "!vhelp" -> "[Vellum] !vhelp, !vellum, !level, !mp, !sleep [Name], !glossy, !minerals, "
                    + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.";
            default -> targetedSleepReply(command, chooseSleepReply);
        };
    }

    private static String targetedSleepReply(String command, IntUnaryOperator chooseSleepReply) {
        var request = TARGETED_SLEEP.matcher(command);
        if (!request.matches() || !ChatChannel.isUsername(request.group(1))) {
            return "";
        }
        String reply = TARGETED_SLEEP_REPLIES.get(chooseSleepReply.applyAsInt(TARGETED_SLEEP_REPLIES.size()));
        return formatReply(reply.formatted(request.group(1)));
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
