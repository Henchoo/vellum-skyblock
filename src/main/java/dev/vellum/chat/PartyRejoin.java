package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;
import java.util.regex.Pattern;

public final class PartyRejoin {
    private static final long TIMEOUT_MILLIS = 5_000;
    private static final String RANKED_PLAYER = "(?:\\[[^\\]\\r\\n]+] +)*([A-Za-z0-9_]{1,16})";
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern LEADER = Pattern.compile("Party Leader: +" + RANKED_PLAYER + "(?: +[●•])?");
    private static final Pattern REMOVED = Pattern.compile(RANKED_PLAYER + " has been removed from the party\\.");

    private String target;
    private long since;
    private boolean waitingForRemoval;

    public String observe(String message, String localPlayer, long now) {
        if (target != null && now - since > TIMEOUT_MILLIS) reset();
        if (target == null) {
            if (!ChatChannel.partyMessage(message).strip().equals("!67")) return null;
            String sender = ChatChannel.partySender(message);
            if (sender.isEmpty() || sender.equalsIgnoreCase(localPlayer)) return null;
            target = sender;
            since = now;
            return "party list";
        }

        String plain = FORMATTING.matcher(message).replaceAll("");
        for (String line : plain.split("\\R")) {
            if (waitingForRemoval) {
                var removed = REMOVED.matcher(line.strip());
                if (removed.matches() && removed.group(1).equalsIgnoreCase(target)) {
                    String command = "party invite " + target;
                    reset();
                    return command;
                }
            } else {
                var leader = LEADER.matcher(line.strip());
                if (!leader.matches()) continue;
                if (!leader.group(1).equalsIgnoreCase(localPlayer)) {
                    reset();
                    return null;
                }
                waitingForRemoval = true;
                since = now;
                return "party kick " + target;
            }
        }
        return null;
    }

    public void reset() {
        target = null;
        waitingForRemoval = false;
    }
}
