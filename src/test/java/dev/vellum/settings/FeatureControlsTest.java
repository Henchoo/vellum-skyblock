package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.client.HeadlessScreenTest;
import dev.vellum.client.VellumClient;
import dev.vellum.dungeons.PositionalMessages.Trigger;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeatureControlsTest extends HeadlessScreenTest {
    @Test
    void petHighlightColorAppliesOnlyAfterSixHexDigits() {
        var settings = VellumClient.chatCopySettings();
        var option = ChatCopyOption.PET_HIGHLIGHT_COLOR;
        int original = settings.get(option);
        try {
            settings.set(option, option.defaultValue());
            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var search = screen.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("pet_highlight_color");
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var field = pane.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            assertEquals("#65E0A6", field.getValue());
            field.setValue("#FF");
            assertEquals(option.defaultValue(), settings.get(option));
            field.setValue("#FF8040");
            assertEquals(0xFF8040, settings.get(option));
            field.setValue("#XYZXYZ");
            assertEquals(0xFF8040, settings.get(option));
        } finally {
            settings.set(option, original);
        }
    }

    @Test
    void partyMasterSwitchDisablesRepliesAndPreservesIndividualChoices() {
        var settings = VellumClient.chatCopySettings();
        var master = ChatCopyOption.PARTY_COMMANDS;
        var level = ChatCopyOption.PARTY_LEVEL;
        int originalMaster = settings.get(master);
        int originalLevel = settings.get(level);
        try {
            settings.set(master, 1);
            settings.set(level, 1);
            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var search = screen.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("party_level");
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var controls = pane.children().stream().filter(CycleButton.class::isInstance)
                    .map(CycleButton.class::cast).toList();
            assertEquals(1, controls.size());
            var group = pane.children().stream().filter(Button.class::isInstance)
                    .map(Button.class::cast).filter(button -> button.getMessage().getString().contains("party_commands.group"))
                    .findFirst().orElseThrow();

            click(screen, controls.getFirst());
            assertFalse(level.enabled());
            assertFalse(group.active);
            assertEquals(1, settings.get(level));

            click(screen, controls.getFirst());
            assertTrue(level.enabled());
            assertTrue(group.active);
        } finally {
            settings.set(master, originalMaster);
            settings.set(level, originalLevel);
        }
    }

    @Test
    void partyDropdownKeepsMultipleChoicesOpenUntilClickingOutside() {
        when(client.font.getSplitter()).thenReturn(new StringSplitter((codePoint, style) -> 0));
        var settings = VellumClient.chatCopySettings();
        var master = ChatCopyOption.PARTY_COMMANDS;
        var level = ChatCopyOption.PARTY_LEVEL;
        var power = ChatCopyOption.PARTY_MAGICAL_POWER;
        int originalMaster = settings.get(master);
        int originalLevel = settings.get(level);
        int originalPower = settings.get(power);
        try {
            settings.set(master, 1);
            settings.set(level, 0);
            settings.set(power, 0);
            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var search = screen.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("party_level");
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var group = pane.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(button -> button.getMessage().getString().contains("party_commands.group"))
                    .findFirst().orElseThrow();
            click(screen, group);
            var choices = checkboxes(screen);
            assertEquals(2, choices.size());
            click(screen, choices.getFirst());
            assertTrue(level.enabled());
            assertEquals(choices, checkboxes(screen));
            click(screen, choices.getLast());
            assertTrue(power.enabled());
            assertTrue(choices.stream().allMatch(Checkbox::selected));

            click(screen, search);
            assertTrue(checkboxes(screen).isEmpty());
            click(screen, group);
            assertTrue(checkboxes(screen).stream().allMatch(Checkbox::selected));
        } finally {
            settings.set(master, originalMaster);
            settings.set(level, originalLevel);
            settings.set(power, originalPower);
        }
    }

    @Test
    void individualPositionToggleKeepsItsMessageText() {
        var settings = VellumClient.chatCopySettings();
        var messages = VellumClient.positionMessages();
        var dungeons = ChatCopyOption.DUNGEONS;
        var positional = ChatCopyOption.POSITIONAL_MESSAGES;
        var trigger = Trigger.I4;
        int originalDungeons = settings.get(dungeons);
        int originalPositional = settings.get(positional);
        boolean originalEnabled = messages.enabled(trigger);
        String originalText = messages.get(trigger);
        try {
            settings.set(dungeons, 1);
            settings.set(positional, 1);
            messages.set(trigger, "Leap to I4");
            messages.setEnabled(trigger, true);
            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var search = screen.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("dungeons.i4");
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var toggle = pane.children().stream().filter(CycleButton.class::isInstance)
                    .map(CycleButton.class::cast).filter(button -> Boolean.TRUE.equals(button.getValue()))
                    .toList().getLast();
            var field = pane.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();

            click(screen, toggle);
            assertFalse(messages.enabled(trigger));
            assertEquals("Leap to I4", field.getValue());
            assertTrue(positional.enabled());

            click(screen, toggle);
            assertTrue(messages.enabled(trigger));
            assertEquals("Leap to I4", messages.messageToSend(trigger));
        } finally {
            messages.set(trigger, originalText);
            messages.setEnabled(trigger, originalEnabled);
            settings.set(positional, originalPositional);
            settings.set(dungeons, originalDungeons);
        }
    }

    private static List<Checkbox> checkboxes(SettingsScreen screen) {
        return screen.children().stream().filter(Checkbox.class::isInstance).map(Checkbox.class::cast).toList();
    }
}
