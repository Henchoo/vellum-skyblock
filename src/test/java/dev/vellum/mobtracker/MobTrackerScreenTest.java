package dev.vellum.mobtracker;

import dev.vellum.client.HeadlessScreenTest;
import java.nio.file.Path;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MobTrackerScreenTest extends HeadlessScreenTest {
    @TempDir Path config;

    @Test
    void keepsMultipleCheckedMobsAcrossSearchesAndReopening() {
        when(client.font.getSplitter()).thenReturn(new StringSplitter((codePoint, style) -> 6));
        Path file = config.resolve("mobs.properties");
        var settings = new MobTrackerSettings(file);
        var screen = new MobTrackerScreen(null, settings);
        screen.init(480, 260);
        var search = screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();

        search.setValue("crypt ghoul");
        click(screen, row(screen));
        search.setValue("LAPIS ZOMBIE");
        click(screen, row(screen));
        assertEquals(2, settings.selectionCount());

        screen.onClose();
        var reopened = new MobTrackerSettings(file);
        assertTrue(reopened.isTracked("crypt ghoul"));
        assertTrue(reopened.isTracked("lapis zombie"));

        screen = new MobTrackerScreen(null, reopened);
        screen.init(480, 260);
        screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .findFirst().orElseThrow().setValue("crypt ghoul");
        var checkbox = row(screen);
        assertTrue(checkbox.selected());
        click(screen, checkbox);
        assertFalse(reopened.isTracked("crypt ghoul"));
        assertTrue(reopened.isTracked("lapis zombie"));
    }

    private static Checkbox row(MobTrackerScreen screen) {
        var list = screen.children().stream().filter(ContainerObjectSelectionList.class::isInstance)
                .map(widget -> (ContainerObjectSelectionList<?>) widget).findFirst().orElseThrow();
        assertEquals(1, list.children().size());
        var row = list.children().getFirst();
        row.extractContent(mock(GuiGraphicsExtractor.class), 0, 0, false, 0);
        return (Checkbox) row.children().getFirst();
    }
}
