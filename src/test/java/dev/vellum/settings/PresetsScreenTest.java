package dev.vellum.settings;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vellum.client.HeadlessScreenTest;
import net.minecraft.client.InputType;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PresetsScreenTest extends HeadlessScreenTest {
    @Test
    void placesPresetControlsInsideTheSharedSettingsFrame(@TempDir Path dir) {
        var screen = new PresetsScreen(mock(SettingsScreen.class), mock(SettingsPreset.class),
                new SavedPresets(dir.resolve("presets.properties")));
        screen.init(650, 400);

        var frame = SettingsGlass.menuFrame(650, 400);
        var copy = button(screen, "copy_current_preset");
        assertEquals(frame.right() - 12, copy.getRight());
        assertEquals(frame.top() + 8, copy.getY());
        assertTrue(screen.mouseClicked(mouse(frame.left() + 13, frame.top() + 42,
                InputConstants.MOUSE_BUTTON_LEFT), false));
        assertInstanceOf(EditBox.class, screen.getFocused());
    }

    @ParameterizedTest
    @EnumSource(value = InputType.class, names = {"MOUSE", "KEYBOARD_TAB"})
    void pastingFocusesTheNewNameAndTypingSavesIt(InputType inputType, @TempDir Path dir) throws Exception {
        var saved = new SavedPresets(dir.resolve("presets.properties"));
        var preset = mock(SettingsPreset.class);
        String code = SettingsPreset.BUILT_IN_CODE;
        when(client.keyboardHandler.getClipboard()).thenReturn(code);
        when(preset.readCode(code)).thenReturn(() -> {});
        var screen = new PresetsScreen(mock(SettingsScreen.class), preset, saved);
        when(client.getLastInputType()).thenReturn(inputType);
        screen.init(550, 330);
        var paste = button(screen, "paste_preset");
        if (inputType.isKeyboard()) {
            var tab = new KeyEvent(InputConstants.KEY_TAB, '\t', 0);
            for (int i = 0; i < screen.children().size() && screen.getFocused() != paste; i++) {
                screen.keyPressed(tab);
            }
            assertSame(paste, screen.getFocused());
            screen.keyPressed(key(InputConstants.KEY_RETURN));
        } else {
            click(screen, paste);
        }
        var name = assertInstanceOf(EditBox.class, screen.getFocused());
        verify(client, atLeastOnce()).onTextInputFocusChange(name, true);
        screen.charTyped(new CharacterEvent('Å'));
        assertEquals("Å", name.getValue());
        click(screen, button(screen, "save_pasted_preset"));
        assertEquals(code, saved.read().getProperty("Å"));
        verify(client, atLeastOnce()).onTextInputFocusChange(name, false);
    }

    private static Button button(PresetsScreen screen, String key) {
        return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(widget -> widget.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents label
                        && label.getKey().equals("screen.vellum.settings." + key))
                .findFirst().orElseThrow();
    }
}
