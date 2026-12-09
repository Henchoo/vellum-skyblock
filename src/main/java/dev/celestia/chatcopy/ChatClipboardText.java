package dev.celestia.chatcopy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

public final class ChatClipboardText {
    private ChatClipboardText() {
    }

    public static String fromMessage(Component message) {
        return ChatFormatting.stripFormatting(message.getString());
    }

    public static String fromLine(FormattedCharSequence line) {
        if (line instanceof CopyableLine copyable) {
            return ChatFormatting.stripFormatting(copyable.logical().getString());
        }
        var text = new StringBuilder();
        line.accept((index, style, codePoint) -> {
            text.appendCodePoint(codePoint);
            return true;
        });
        return ChatFormatting.stripFormatting(text.toString());
    }

    public record CopyableLine(FormattedCharSequence visual, FormattedText logical) implements FormattedCharSequence {
        @Override
        public boolean accept(FormattedCharSink sink) {
            return visual.accept(sink);
        }
    }
}
