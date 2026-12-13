package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;

public final class PartySleep {
    private static final long ROSTER_TIMEOUT_MILLIS = 5_000;
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern ROSTER_SIZE = Pattern.compile("Party Members \\(([0-9]{1,3})\\)");
    private static final Pattern ROSTER_ROW = Pattern.compile("Party (Leader|Moderators|Members): (.+)");
    private static final Pattern PLAYER = Pattern.compile("(?:\\[[^\\]]+]\\h*)*([A-Za-z0-9_]{1,16})");
    private static final Pattern SEPARATOR = Pattern.compile("[-─]{5,}(?: \\(x[0-9]+\\))?");
    private static final Pattern PARTY_CHANGED = Pattern.compile(
            "You (?:have joined .+ party!|have been kicked from the party by .+)"
                    + "|The party was disbanded .+|You are not currently in a party\\."
                    + "|.+ (?:joined the party|has left the party|has been removed from the party)\\."
                    + "|Kicked .+ because they were offline\\."
                    + "|.+ was removed from your party because they disconnected\\."
                    + "|The party was transferred to .+ because .+ left");

    private record Request(String sender, String prefix) {}

    public record Update(boolean requestRoster, List<String> replies) {}

    private final LinkedHashSet<Request> pending = new LinkedHashSet<>();
    private final LinkedHashMap<String, String> members = new LinkedHashMap<>();
    private long requestedAt;
    private int expectedMembers;
    private boolean leaderSeen;

    public Update observe(String message, long now) {
        return observe(message, now, ThreadLocalRandom.current()::nextInt);
    }

    Update observe(String message, long now, IntUnaryOperator chooseReply) {
        if (!pending.isEmpty() && now - requestedAt >= ROSTER_TIMEOUT_MILLIS) reset();
        String prefix = PartyCommands.sleepPrefix(message);
        if (!prefix.isEmpty()) {
            boolean requestRoster = pending.isEmpty();
            if (requestRoster) requestedAt = now;
            pending.add(new Request(normalize(ChatChannel.partySender(message)), normalize(prefix)));
            return new Update(requestRoster, List.of());
        }
        if (pending.isEmpty() || ChatChannel.destination(message) != ChatChannel.ALL) {
            return new Update(false, List.of());
        }
        if (PartyCommands.changesParty(message)) reset();
        for (String line : FORMATTING.matcher(message).replaceAll("").lines().map(String::strip).toList()) {
            if (pending.isEmpty()) break;
            if (PARTY_CHANGED.matcher(line).matches()) {
                reset();
                break;
            }
            if (leaderSeen && SEPARATOR.matcher(line).matches()) {
                return new Update(false, finish(chooseReply));
            }
            readRosterLine(line);
        }
        return new Update(false, List.of());
    }

    private void readRosterLine(String line) {
        var size = ROSTER_SIZE.matcher(line);
        if (size.matches()) {
            expectedMembers = Integer.parseInt(size.group(1));
            return;
        }
        var row = ROSTER_ROW.matcher(line);
        if (expectedMembers == 0 || !row.matches()) return;
        if (row.group(1).equals("Leader")) {
            members.clear();
            leaderSeen = true;
        }
        if (!leaderSeen) return;
        for (String entry : row.group(2).split("●")) {
            var player = PLAYER.matcher(entry.strip());
            if (player.matches()) members.put(normalize(player.group(1)), player.group(1));
        }
    }

    private List<String> finish(IntUnaryOperator chooseReply) {
        var replies = new ArrayList<String>();
        if (expectedMembers == members.size()) {
            for (Request request : pending) {
                if (!members.containsKey(request.sender())) continue;
                String name = members.get(request.prefix());
                if (name == null) {
                    var matches = members.entrySet().stream()
                            .filter(entry -> entry.getKey().startsWith(request.prefix()))
                            .map(Map.Entry::getValue).toList();
                    if (matches.size() == 1) name = matches.getFirst();
                    else replies.add(PartyCommands.formatReply(matches.isEmpty()
                            ? "No party member matches " + request.prefix() + "."
                            : "More than one party member matches " + request.prefix() + ". Try a longer name."));
                }
                if (name != null) replies.add(PartyCommands.targetedSleepReply(name, chooseReply));
            }
        }
        reset();
        return replies;
    }

    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public void reset() {
        pending.clear();
        members.clear();
        expectedMembers = 0;
        leaderSeen = false;
    }
}
