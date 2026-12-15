package dev.vellum.chat;

import dev.vellum.chattabs.ChatChannel;
import java.util.regex.Pattern;

public final class PartyRejoin {
    private static final long TIMEOUT_MILLIS = 5_000;
    private static final long COMMAND_INTERVAL_MILLIS = 2_000;
    private static final String RANKED_PLAYER = "(?:\\[[^\\]\\r\\n]+] +)*([A-Za-z0-9_]{1,16})";
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern REMOVED = Pattern.compile(RANKED_PLAYER + " has been removed from the party\\.");

    private String target;
    private long kickSentAt;
    private boolean removalConfirmed;

    public String observe(String message, String localPlayer, boolean isLeader, long now) {
        return observe(message, localPlayer, isLeader, now, true);
    }

    public String observe(String message, String localPlayer, boolean isLeader, long now, boolean allowNewRequest) {
        if (!isLeader) {
            reset();
            return null;
        }
        expire(now);
        if (target == null) {
            if (!allowNewRequest || !ChatChannel.partyMessage(message).strip().equals("!67")) return null;
            String sender = ChatChannel.partySender(message);
            if (sender.isEmpty() || sender.equalsIgnoreCase(localPlayer)) return null;
            target = sender;
            kickSentAt = now;
            return "party kick " + target;
        }

        String plain = FORMATTING.matcher(message).replaceAll("");
        for (String line : plain.split("\\R")) {
            var removed = REMOVED.matcher(line.strip());
            if (removed.matches() && removed.group(1).equalsIgnoreCase(target)) {
                removalConfirmed = true;
                break;
            }
        }
        return null;
    }

    public String tick(boolean isLeader, long now) {
        if (!isLeader) {
            reset();
            return null;
        }
        expire(now);
        if (!removalConfirmed || now - kickSentAt < COMMAND_INTERVAL_MILLIS) return null;
        String command = "party invite " + target;
        reset();
        return command;
    }

    private void expire(long now) {
        if (target != null && !removalConfirmed && now - kickSentAt > TIMEOUT_MILLIS) reset();
    }

    public void reset() {
        target = null;
        removalConfirmed = false;
    }
}
