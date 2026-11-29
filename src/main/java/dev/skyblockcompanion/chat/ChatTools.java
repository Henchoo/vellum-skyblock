package dev.skyblockcompanion.chat;

import dev.skyblockcompanion.chatcopy.ChatClipboardText;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ChatTools {
    public static final int HISTORY_LIMIT = 16384;
    public static String lastQuery = "";
    private static String filter = "";

    private ChatTools() {}

    public static void setFilter(String query) { filter = query.toLowerCase(Locale.ROOT); }

    public static boolean matches(Component message) {
        return filter.isEmpty() || ChatClipboardText.fromMessage(message).toLowerCase(Locale.ROOT).contains(filter);
    }

    public static boolean isSeparator(Component message) {
        return message.getContents() instanceof TranslatableContents text && text.getKey().equals("vellum.chat.boundary");
    }
}
