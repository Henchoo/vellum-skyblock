package dev.celestia.skyblockitems;

import dev.celestia.client.HeadlessScreenTest;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class MobDropPreviewTest extends HeadlessScreenTest {
    @Test
    void successfulPreviewDrawsWithoutPlaceholder() {
        var graphics = mock(GuiGraphicsExtractor.class);
        var render = mock(Runnable.class);
        var preview = new MobDropPreview("minecraft:zombie", 60, 40);

        preview.draw(graphics, render);

        verify(render).run();
        verifyNoInteractions(graphics);
    }

    @Test
    void missingEntityIdDrawsRedSquareOnCurrentAndLaterFrames() {
        var graphics = mock(GuiGraphicsExtractor.class);
        var render = mock(Runnable.class);
        var preview = new MobDropPreview("minecraft:zombie", 60, 40);
        doThrow(new IllegalStateException("Tried to access entity ID before ID assignment")).when(render).run();

        assertDoesNotThrow(() -> preview.draw(graphics, render));
        verify(graphics).fill(52, 32, 68, 48, 0xFFFF0000);

        preview.draw(graphics, render);
        verify(graphics, times(2)).fill(52, 32, 68, 48, 0xFFFF0000);
        verify(render).run();
        verifyNoInteractions(client);
    }
}
