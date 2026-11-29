package dev.skyblockcompanion.chat;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.network.chat.*;
import org.slf4j.LoggerFactory;

public final class ChatArchive {
    private ChatArchive() {}

    public static void save(Path path, List<GuiMessage> messages, Collection<String> sent) {
        JsonObject root = new JsonObject();
        JsonArray rows = new JsonArray();
        for (GuiMessage message : messages) {
            JsonObject row = new JsonObject();
            row.add("text", ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, message.content())
                    .result().orElseGet(() -> new JsonPrimitive(message.content().getString())));
            row.addProperty("source", message.source().name());
            var time = ChatTimestamp.time(message);
            if (time != null) row.addProperty("timestamp", time.toEpochMilli());
            rows.add(row);
        }
        root.add("messages", rows);
        JsonArray recent = new JsonArray();
        sent.forEach(recent::add);
        root.add("sent", recent);
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.writeString(temp, root.toString());
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { LoggerFactory.getLogger("vellum").warn("Could not save chat history", e); }
    }

    public static void load(Path path, List<GuiMessage> messages, Collection<String> sent) {
        if (!Files.isRegularFile(path)) return;
        try (var reader = Files.newBufferedReader(path)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            var restored = new ArrayList<GuiMessage>();
            var history = new ArrayList<String>();
            for (var element : root.getAsJsonArray("messages")) {
                var row = element.getAsJsonObject();
                var text = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, row.get("text")).result();
                if (text.isPresent() && !ChatTools.isSeparator(text.get())) {
                    var message = new GuiMessage(-10000, text.get(), null,
                            GuiMessageSource.valueOf(row.get("source").getAsString()), null);
                    restored.add(message);
                    if (row.has("timestamp")) ChatTimestamp.remember(message,
                            java.time.Instant.ofEpochMilli(row.get("timestamp").getAsLong()));
                }
                if (restored.size() == ChatTools.HISTORY_LIMIT) break;
            }
            for (var entry : root.getAsJsonArray("sent")) history.add(entry.getAsString());
            messages.addAll(restored);
            sent.clear();
            sent.addAll(history);
        } catch (IOException | RuntimeException e) { LoggerFactory.getLogger("vellum").warn("Could not restore chat history", e); }
    }
}
