package dev.vellum.skyblockitems;

import dev.vellum.client.HeadlessScreenTest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MobDropPreviewTest extends HeadlessScreenTest {
    @Test
    void successfulPreviewDoesNotQueueRecovery() {
        Minecraft client = mock(Minecraft.class);
        Runnable draw = mock(Runnable.class);
        var preview = new MobDropPreview(client, null, "minecraft:zombie");

        preview.draw(draw);

        verify(draw).run();
        verifyNoInteractions(client);
    }

    @Test
    void missingEntityIdQueuesOneRecoveryAndStopsDrawing() {
        ClientLevel level = mock(ClientLevel.class);
        client.level = level;
        var preview = new MobDropPreview(client, level, "minecraft:zombie");
        Runnable draw = mock(Runnable.class);
        doThrow(new IllegalStateException("Tried to access entity ID before ID assignment")).when(draw).run();

        assertDoesNotThrow(() -> preview.draw(draw));
        preview.draw(draw);

        verify(draw).run();
        var recovery = ArgumentCaptor.forClass(Runnable.class);
        verify(client).schedule(recovery.capture());
        verifyNoMoreInteractions(client);
        recovery.getValue().run();
        var screen = ArgumentCaptor.forClass(DisconnectedScreen.class);
        var disconnect = inOrder(level, client);
        disconnect.verify(level).disconnect(
                Component.translatable("screen.vellum.rei.preview_error.message", "minecraft:zombie"));
        disconnect.verify(client).disconnect(screen.capture(), eq(false));
        var title = (TranslatableContents) screen.getValue().getTitle().getContents();
        assertEquals("screen.vellum.rei.preview_error.title", title.getKey());
    }

    @Test
    void queuedRecoveryLeavesAReplacementWorldAlone() {
        Minecraft client = mock(Minecraft.class);
        ClientLevel level = mock(ClientLevel.class);
        client.level = level;
        var preview = new MobDropPreview(client, level, "minecraft:zombie");
        preview.draw(() -> { throw new IllegalStateException("Preview failed"); });

        var recovery = ArgumentCaptor.forClass(Runnable.class);
        verify(client).schedule(recovery.capture());
        client.level = mock(ClientLevel.class);
        recovery.getValue().run();
        verifyNoInteractions(level);
        verifyNoMoreInteractions(client);
    }
}
