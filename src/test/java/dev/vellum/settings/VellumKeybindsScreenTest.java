package dev.vellum.settings;

import dev.vellum.client.HeadlessScreenTest;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.network.chat.CommonComponents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VellumKeybindsScreenTest extends HeadlessScreenTest {
    @Test
    void placesTheListAndDoneButtonInsideTheSharedFrame() throws ReflectiveOperationException {
        field(Options.class, client.options, "keyMappings", new KeyMapping[0]);
        var screen = new VellumKeybindsScreen(null, client.options);
        screen.init(650, 400);

        var frame = SettingsGlass.menuFrame(650, 400);
        var list = screen.children().stream().filter(KeyBindsList.class::isInstance)
                .map(KeyBindsList.class::cast).findFirst().orElseThrow();
        var done = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getMessage().equals(CommonComponents.GUI_DONE)).findFirst().orElseThrow();
        assertEquals(frame.top() + 41, list.getY());
        assertEquals(frame.bottom() - 34, list.getBottom());
        assertTrue(list.getRowRight() + 14 <= frame.right() - 12);
        assertEquals(frame.right() - 12, done.getRight());
        assertEquals(frame.bottom() - 26, done.getY());
    }
}
