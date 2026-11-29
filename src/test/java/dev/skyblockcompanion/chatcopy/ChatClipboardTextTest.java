package dev.skyblockcompanion.chatcopy;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatClipboardTextTest {
    @Test
    void removesLegacyFormattingFromCopiedMessage() {
        Component message = Component.literal("\u00a76[SBO] \u00a7eUpdate available: ")
                .append(Component.literal("\u00a7a0.8.1-beta.1-26.2 \u00a7b[Click]\u00a7r"));

        assertEquals("[SBO] Update available: 0.8.1-beta.1-26.2 [Click]",
                ChatClipboardText.fromMessage(message));
    }
}
