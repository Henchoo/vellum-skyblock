package dev.celestia.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.celestia.settings.SettingsScreen;
import dev.celestia.settings.CelestiaKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.ToggleKeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KeyBindsScreenTest extends HeadlessScreenTest {
    @Test
    void celestiaSettingsEditsTheSameBindingAsVanillaAndResetsOnlyCelestia() throws ReflectiveOperationException {
        var slotEdit = CelestiaKeybind.SLOT_EDIT.mapping();
        var vanilla = new KeyMapping("test.celestia.vanilla", InputConstants.KEY_A, KeyMapping.Category.MISC);
        vanilla.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B));
        field(Options.class, client.options, "keyMappings", new KeyMapping[]{vanilla, slotEdit});
        try {
            var settings = new SettingsScreen(null);
            settings.init(480, 320);
            click(settings, button(settings, "screen.celestia.keybinds"));
            var opened = ArgumentCaptor.forClass(CelestiaKeybindsScreen.class);
            verify(client.gui).setScreen(opened.capture());
            var celestia = opened.getValue();
            celestia.init(480, 320);
            var celestiaRows = list(celestia).children();
            assertEquals(2, celestiaRows.size());
            var row = (KeyBindsList.KeyEntry) celestiaRows.get(1);
            row.extractContent(mock(GuiGraphicsExtractor.class, RETURNS_DEEP_STUBS), 0, 0, false, 0);
            click(celestia, (Button) row.children().getFirst());
            assertSame(slotEdit, celestia.selectedKey);
            assertTrue(celestia.keyPressed(key(InputConstants.KEY_K)));
            assertTrue(slotEdit.matches(key(InputConstants.KEY_K)));
            celestia.removed();
            verify(client.options, atLeastOnce()).save();

            var vanillaScreen = new KeyBindsScreen(null, client.options);
            vanillaScreen.init(480, 320);
            var vanillaRows = list(vanillaScreen).children();
            assertEquals(4, vanillaRows.size());
            var sharedRow = (KeyBindsList.KeyEntry) vanillaRows.getLast();
            assertEquals(slotEdit.getTranslatedKeyMessage(), ((Button) sharedRow.children().getFirst()).getMessage());

            var resetAll = button(celestia, "controls.resetAll");
            click(celestia, resetAll);
            assertTrue(slotEdit.isDefault());
            assertTrue(vanilla.matches(key(InputConstants.KEY_B)));
        } finally {
            slotEdit.setKey(slotEdit.getDefaultKey());
            KeyMapping.resetMapping();
        }
    }

    @Test
    void heldBindingsHonorRemapsUnbindAndBothDefaultModifierKeys() {
        var swap = CelestiaKeybind.SLOT_SWAP;
        var key = swap.mapping();
        try {
            assertTrue(swap.held(value -> value == InputConstants.KEY_LSHIFT, value -> false));
            assertTrue(swap.held(value -> value == InputConstants.KEY_RSHIFT, value -> false));
            key.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
            assertFalse(swap.held(value -> value == InputConstants.KEY_RSHIFT, value -> false));
            assertTrue(swap.held(value -> value == InputConstants.KEY_K, value -> false));
            key.setKey(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_MIDDLE));
            assertTrue(swap.held(value -> false, value -> value == InputConstants.MOUSE_BUTTON_MIDDLE));
            key.setKey(InputConstants.UNKNOWN);
            assertFalse(swap.held(value -> true, value -> true));
        } finally {
            key.setKey(key.getDefaultKey());
        }
    }

    private static KeyBindsList list(KeyBindsScreen screen) {
        return screen.children().stream().filter(KeyBindsList.class::isInstance)
                .map(KeyBindsList.class::cast).findFirst().orElseThrow();
    }

    private static Button button(net.minecraft.client.gui.screens.Screen screen, String label) {
        return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getMessage().getContents() instanceof TranslatableContents text
                        && label.equals(text.getKey())).findFirst().orElseThrow();
    }

    @Test
    void unbindClearsTheMappingAndResetRestoresIt() throws ReflectiveOperationException {
        var binding = new ToggleKeyMapping(
                "test.celestia.unbind", InputConstants.KEY_A, KeyMapping.Category.MISC, () -> true, true);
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
                .filter(button -> button.getMessage().getString().equals("celestia.controls.unbind"))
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
