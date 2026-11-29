package dev.skyblockcompanion.chatcopy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class ChatClipboardText {
    private ChatClipboardText() {
    }

    public static String fromMessage(Component message) {
        return ChatFormatting.stripFormatting(message.getString());
    }
}
