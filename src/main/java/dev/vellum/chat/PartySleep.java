package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;

public final class PartySleep {
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final String PLAYER = "(?:\\[[^\\]]+]\\h*)*([A-Za-z0-9_]{1,16})";
    private static final Pattern PLAYER_NAME = Pattern.compile(PLAYER);
    private static final Pattern JOINED_PARTY = Pattern.compile(
            "You (?:have )?joined " + PLAYER + "'s? party[!.]");
    private static final Pattern MEMBER_JOINED = Pattern.compile(PLAYER + " joined the party\\."
            + "|Party Finder > " + PLAYER + " joined the (?:dungeon )?group! \\(.+\\)");
    private static final Pattern MEMBER_LEFT = Pattern.compile(
            PLAYER + " (?:has left the party|has been removed from the party"
                    + "|was removed from your party because they disconnected)\\."
                    + "|Kicked " + PLAYER + " because they were offline\\.");
    private static final Pattern TRANSFERRED = Pattern.compile(
            "The party was transferred to " + PLAYER + " (by|because) " + PLAYER + "(?: left)?");
    private static final Pattern INVITED = Pattern.compile(
            PLAYER + " invited " + PLAYER + " to the party! They have 60 seconds to accept\\.");
    private static final Pattern PARTY_ENDED = Pattern.compile(
            "You have been kicked from the party by .+|The party was disbanded .+"
                    + "|You are not currently in a party\\.");
    private static final String JOINED_WITH = "You'll be partying with: ";
    private static final Pattern ROSTER_SIZE = Pattern.compile("Party Members \\(([0-9]{1,3})\\)");
    private static final Pattern ROSTER_ROW = Pattern.compile("Party (Leader|Moderators|Members): (.+)");
    private static final Pattern SEPARATOR = Pattern.compile("[-─]{5,}(?: \\(x[0-9]+\\))?");

    private final Map<String, String> members = new LinkedHashMap<>();
    private final Map<String, String> listedMembers = new LinkedHashMap<>();
    private int expectedMembers;
    private String leader;
    private String listedLeader;

    public boolean isLeader(String player) {
        return player.equalsIgnoreCase(leader);
    }

    public List<String> knownMembers() {
        return List.copyOf(members.values());
    }

    public String observe(String message, String localPlayer) {
        return observe(message, localPlayer, ThreadLocalRandom.current()::nextInt);
    }

    String observe(String message, String localPlayer, IntUnaryOperator chooseReply) {
        String sender = ChatChannel.partySender(message);
        if (!sender.isEmpty()) {
            addMember(localPlayer);
            addMember(sender);
            String prefix = PartyCommands.sleepPrefix(message);
            return prefix.isEmpty() ? "" : replyTo(prefix, chooseReply);
        }
        if (ChatChannel.destination(message) == ChatChannel.ALL) {
            FORMATTING.matcher(message).replaceAll("").lines()
                    .map(String::strip).forEach(line -> observeNotice(line, localPlayer));
        }
        return "";
    }

    private void observeNotice(String line, String localPlayer) {
        var joinedParty = JOINED_PARTY.matcher(line);
        var joinedMember = MEMBER_JOINED.matcher(line);
        var leftMember = MEMBER_LEFT.matcher(line);
        var transferred = TRANSFERRED.matcher(line);
        var invited = INVITED.matcher(line);
        if (joinedParty.matches()) {
            reset();
            addMember(localPlayer);
            addMember(joinedParty.group(1));
            leader = joinedParty.group(1);
        } else if (PartyCommands.changesParty(line) || PARTY_ENDED.matcher(line).matches()) {
            reset();
        } else if (line.startsWith(JOINED_WITH)) {
            clearListedMembers();
            addMember(localPlayer);
            readNames(line.substring(JOINED_WITH.length()), ",", members);
        } else if (joinedMember.matches()) {
            clearListedMembers();
            addMember(localPlayer);
            addMember(joinedMember.group(1) == null ? joinedMember.group(2) : joinedMember.group(1));
        } else if (leftMember.matches()) {
            clearListedMembers();
            removeMember(leftMember.group(1) == null ? leftMember.group(2) : leftMember.group(1), localPlayer);
        } else if (transferred.matches()) {
            clearListedMembers();
            addMember(localPlayer);
            addMember(transferred.group(1));
            leader = transferred.group(1);
            if (transferred.group(2).equals("because")) removeMember(transferred.group(3), localPlayer);
            else addMember(transferred.group(3));
        } else if (invited.matches()) {
            addMember(localPlayer);
            addMember(invited.group(1));
        } else if (line.equals("Party Finder > Your party has been queued in the dungeon finder!")) {
            addMember(localPlayer);
        } else {
            observeRoster(line);
        }
    }

    private void observeRoster(String line) {
        var size = ROSTER_SIZE.matcher(line);
        if (size.matches()) {
            clearListedMembers();
            expectedMembers = Integer.parseInt(size.group(1));
        } else if (expectedMembers > 0) {
            var row = ROSTER_ROW.matcher(line);
            if (row.matches()) {
                readNames(row.group(2), "●", listedMembers);
                if (row.group(1).equals("Leader")) {
                    var listed = PLAYER_NAME.matcher(row.group(2).replace("●", "").strip());
                    listedLeader = listed.matches() ? listed.group(1) : null;
                }
            } else if (SEPARATOR.matcher(line).matches()) {
                if (listedMembers.size() == expectedMembers) {
                    members.clear();
                    members.putAll(listedMembers);
                    leader = listedLeader;
                }
                clearListedMembers();
            }
        }
    }

    private static void readNames(String text, String separator, Map<String, String> destination) {
        for (String entry : text.split(separator)) {
            var player = PLAYER_NAME.matcher(entry.strip());
            if (player.matches()) destination.put(normalize(player.group(1)), player.group(1));
        }
    }

    private void addMember(String name) {
        members.put(normalize(name), name);
    }

    private void removeMember(String name, String localPlayer) {
        if (name.equalsIgnoreCase(localPlayer)) reset();
        else {
            members.remove(normalize(name));
            if (name.equalsIgnoreCase(leader)) leader = null;
        }
    }

    private String replyTo(String prefix, IntUnaryOperator chooseReply) {
        String normalized = normalize(prefix);
        String exact = members.get(normalized);
        if (exact != null) return PartyCommands.targetedSleepReply(exact, chooseReply);

        var matches = members.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(normalized))
                .map(Map.Entry::getValue).toList();
        if (matches.size() == 1) return PartyCommands.targetedSleepReply(matches.getFirst(), chooseReply);
        return PartyCommands.formatReply(matches.isEmpty()
                ? "No known party member matches " + prefix + "."
                : "More than one known party member matches " + prefix + ". Try a longer name.");
    }

    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private void clearListedMembers() {
        listedMembers.clear();
        expectedMembers = 0;
        listedLeader = null;
    }

    public void reset() {
        members.clear();
        leader = null;
        clearListedMembers();
    }
}
