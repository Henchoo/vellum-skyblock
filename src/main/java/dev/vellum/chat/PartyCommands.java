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
            "Good night to whoever is tapping out. The next Sea Emperor is tomorrow's problem.",
            "The Experimentation Table can wait. You've done enough clicking for tonight.",
            "The King has one last commission for the party. Get some sleep.",
            "The Personal Compactor turned all those yawns into an Enchanted Yawn. Good night.",
            "The Rift timer is up. Back to your regularly scheduled bedtime.",
            "The Barn is quiet, the crops are watered, and the Replenish hoe is off duty.",
            "The last burrow leads straight to bed. The Griffin can finish the route tomorrow.",
            "The Bits Shop is sold out of excuses to stay up. Good night, party.",
            "The museum has accepted tonight's final donation: everyone's remaining energy.",
            "The Crystal Nucleus has five crystals. This party needs at least eight hours.",
            "The Catacombs elevator is closing for the night. Please take all blankets with you.",
            "The Traveling Zoo is closed. Even the Blue Whale has called it a night.");

    private static final List<String> TARGETED_SLEEP_REPLIES = List.of(
            "RARE DROP! %s found a Legendary Pillow. Right-click to claim eight hours of sleep.",
            "DUNGEON COMPLETE! %s earned S+ and unlocked the right to log off.",
            "BID ACCEPTED! %s won eight hours of sleep for exactly zero coins.",
            "QUEST STARTED! %s must find the bed before saying 'one more run' again.",
            "RNG METER FULL! %s's next guaranteed drop is a full night's sleep.",
            "FORGE COMPLETE! %s's blanket is ready. Collect it before the next commission.",
            "PARTY FINDER: %s joined Bedtime (1/1). No requirements. Good night!",
            "JERRY DELIVERY! %s has a pillow waiting on the island. Pick it up and call it a night.",
            "COLLECTION UNLOCKED! %s reached Pillow I by getting into bed.",
            "SKILL LEVEL UP! %s reached Sleeping 50. The next level unlocks after breakfast.",
            "CO-OP NOTICE! %s has put the island in quiet mode until morning.",
            "MINION REPORT! %s's minions have agreed to cover the night shift.",
            "EXPERIMENT COMPLETE! %s remembered every tile except the one that said stay up.",
            "SLAYER QUEST COMPLETE! %s defeated the urge to queue one more run.",
            "RIFT TIME EXPIRED! %s has been warped directly to bed.",
            "MUSEUM DONATION! %s donated tonight's last bit of energy to the curator.",
            "GARDEN VISITOR! %s accepted a request for eight hours away from the crops.",
            "CRIMSON ISLE REPUTATION! %s gained favor with both factions by calling it a night.",
            "COMMISSION COMPLETE! %s can claim the reward after a full night's rest.",
            "FISHING ALERT! %s reeled in a blanket. The sea creatures can wait.",
            "WARDROBE SWAP! %s equipped pajamas and gained immunity to one more run.",
            "POWER SELECTED! %s switched to Well Rested. Maxwell approves.",
            "PET SITTER UPDATE! %s left the pets with Kat and remembered to get some rest too.",
            "BANK DEPOSIT! %s put tonight's coins away and closed the vault until morning.",
            "TELEPORT PAD ACTIVATED! %s arrived at the bedroom with zero travel time.",
            "NUCLEUS RUN COMPLETE! %s turned in five crystals and earned a quiet night.",
            "BINGO COMPLETE! %s checked off the final square by logging off on time.",
            "RECIPE UNLOCKED! %s can craft one good night's sleep with a pillow and a blanket.",
            "BAZAAR FILL! %s's order for a quiet evening just filled in full.",
            "DUNGEON CHEST OPENED! %s chose the free chest and pulled an early bedtime.");
    private PartyCommands() {}

    public static String formatReply(String message) {
        String body = message.stripLeading();
        while (body.regionMatches(true, 0, REPLY_PREFIX, 0, REPLY_PREFIX.length())) {
            body = body.substring(REPLY_PREFIX.length()).stripLeading();
        }
        if (body.isEmpty()) return REPLY_PREFIX;

        int first = body.codePointAt(0);
        return REPLY_PREFIX + Character.toString(Character.toUpperCase(first)) + body.substring(Character.charCount(first));
    }

    public static String reply(String message, String version) {
        return reply(message, version, ThreadLocalRandom.current()::nextInt);
    }

    static String reply(String message, String version, IntUnaryOperator chooseSleepReply) {
        return switch (ChatChannel.partyMessage(message).strip().toLowerCase(Locale.ROOT)) {
            case "!vellum" -> "[Vellum] Version " + version;
            case "!sleep" -> formatReply(SLEEP_REPLIES.get(chooseSleepReply.applyAsInt(SLEEP_REPLIES.size())));
            case "!vhelp" -> helpReply(true, true, true, true, true, true, true);
            default -> "";
        };
    }

    public static String helpReply(boolean version, boolean level, boolean magicalPower, boolean sleep,
                                   boolean glossy, boolean minerals, boolean slayer) {
        var commands = new java.util.StringJoiner(", ", REPLY_PREFIX, ".");
        commands.add("!vhelp");
        if (version) commands.add("!vellum");
        if (level) commands.add("!level");
        if (magicalPower) commands.add("!mp");
        if (sleep) commands.add("!sleep [Name]");
        if (glossy) commands.add("!glossy");
        if (minerals) commands.add("!minerals");
        if (slayer) commands.add("!<Slayer drop> (!warden, !judge, !overflux)").add("!since <drop>");
        return commands.toString();
    }

    static String sleepPrefix(String message) {
        var request = TARGETED_SLEEP.matcher(ChatChannel.partyMessage(message).strip());
        return request.matches() && ChatChannel.isUsername(request.group(1)) ? request.group(1) : "";
    }

    static String targetedSleepReply(String username, IntUnaryOperator chooseSleepReply) {
        String reply = TARGETED_SLEEP_REPLIES.get(chooseSleepReply.applyAsInt(TARGETED_SLEEP_REPLIES.size()));
        return formatReply(reply.formatted(username));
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
