package dev.skyblockcompanion.chat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ChatToolsTest {
    @Test void searchIgnoresCaseAndFormattingAndTreatsPunctuationLiterally() {
        ChatTools.setFilter("sBo.");
        try {
            assertTrue(ChatTools.matches(Component.literal("New \u00a76SBO.update")));
            assertFalse(ChatTools.matches(Component.literal("New SBO update")));
        } finally {
            ChatTools.setFilter("");
        }
    }

    @Test void historyRoundTripPreservesOrderingAndSentMessages(@TempDir Path dir) {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var path = dir.resolve("chat.json");
        var message = new GuiMessage(15, Component.literal("Hello").withColor(0x336699),
                null, GuiMessageSource.PLAYER, null);
        var time = java.time.Instant.parse("2026-11-29T09:41:00Z");
        ChatTimestamp.remember(message, time);
        ChatArchive.save(path, List.of(message), List.of("/warp hub", "hello"));
        var received = new ArrayList<GuiMessage>();
        var sent = new ArrayList<String>();
        ChatArchive.load(path, received, sent);
        assertEquals(message.content(), received.getFirst().content());
        assertEquals(time, ChatTimestamp.time(received.getFirst()));
        assertEquals("2m ago", ChatTimestamp.format(time, false, time.plusSeconds(121), java.time.ZoneOffset.UTC));
        assertEquals("09:41:00", ChatTimestamp.format(time, true, time, java.time.ZoneOffset.UTC));
        assertEquals(message.source(), received.getFirst().source());
        assertEquals(List.of("/warp hub", "hello"), sent);
    }
}
