package dev.celestia.chat;

import dev.celestia.chatcopy.ChatClipboardText;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ChatTools {
    public static final int HISTORY_LIMIT = 16384;
    private static String filter = "";

    private ChatTools() {}

    public static boolean setFilter(String query) {
        String next = query.toLowerCase(Locale.ROOT);
        if (filter.equals(next)) return false;
        filter = next;
        return true;
    }

    public static boolean matches(Component message) {
        return filter.isEmpty() || ChatClipboardText.fromMessage(message).toLowerCase(Locale.ROOT).contains(filter);
    }

    public static boolean isSeparator(Component message) {
        return message.getContents() instanceof TranslatableContents text && text.getKey().equals("celestia.chat.boundary");
    }
}
