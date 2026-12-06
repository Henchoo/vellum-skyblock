package dev.vellum.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.ToggleKeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KeyBindsScreenTest extends HeadlessScreenTest {
    @Test
    void unbindClearsTheMappingAndResetRestoresIt() throws ReflectiveOperationException {
        var binding = new ToggleKeyMapping(
                "test.vellum.unbind", InputConstants.KEY_A, KeyMapping.Category.MISC, () -> true, true);
        binding.setDown(true);
        KeyMapping.releaseAll();
        field(Options.class, client.options, "keyMappings", new KeyMapping[]{binding});
        var screen = new KeyBindsScreen(null, client.options);
        screen.init(480, 320);

        var list = (KeyBindsList) screen.children().stream()
                .filter(KeyBindsList.class::isInstance).findFirst().orElseThrow();
        var row = (KeyBindsList.KeyEntry) list.children().get(1);
        var buttons = row.children().stream().map(Button.class::cast).toList();
        var reset = buttons.get(1);
        var unbind = buttons.stream()
                .filter(button -> button.getMessage().getString().equals("vellum.controls.unbind"))
                .findFirst().orElseThrow();
        row.extractContent(mock(GuiGraphicsExtractor.class, RETURNS_DEEP_STUBS), 0, 0, false, 0);

        assertTrue(unbind.active);
        assertFalse(reset.active);
        click(screen, unbind);

        KeyMapping.restoreToggleStatesOnScreenClosed();
        assertFalse(binding.isDown());
        assertTrue(binding.isUnbound());
        assertEquals(InputConstants.UNKNOWN.getName(), binding.saveString());
        KeyMapping.click(binding.getDefaultKey());
        assertFalse(binding.consumeClick());
        assertFalse(unbind.active);
        assertTrue(reset.active);

        click(screen, reset);

        assertTrue(binding.isDefault());
        KeyMapping.click(binding.getDefaultKey());
        assertTrue(binding.consumeClick());
        assertTrue(unbind.active);
        assertFalse(reset.active);
    }
}
