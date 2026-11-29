package dev.skyblockcompanion.chat;

import com.google.common.collect.MapMaker;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.MessageSignature;

public final class ChatTimestamp {
    private static final Map<MessageSignature, Instant> sent = new MapMaker().weakKeys().makeMap();
    private static final Map<GuiMessage, Instant> times = new MapMaker().weakKeys().makeMap();
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private ChatTimestamp() {}

    public static void sent(MessageSignature signature, Instant time) {
        if (signature != null) sent.put(signature, time);
    }

    public static void received(GuiMessage message) {
        Instant time = message.signature() == null ? null : sent.remove(message.signature());
        remember(message, time == null ? Instant.now() : time);
    }

    public static void remember(GuiMessage message, Instant time) { times.put(message, time); }
    public static Instant time(GuiMessage message) { return times.get(message); }

    public static String format(Instant time, boolean clock, Instant now, ZoneId zone) {
        if (clock) return CLOCK.format(time.atZone(zone));
        long seconds = Math.max(0, Duration.between(time, now).getSeconds());
        if (seconds < 60) return seconds + "s ago";
        if (seconds < 3600) return seconds / 60 + "m ago";
        if (seconds < 86400) return seconds / 3600 + "h ago";
        return seconds / 86400 + "d ago";
    }
}
