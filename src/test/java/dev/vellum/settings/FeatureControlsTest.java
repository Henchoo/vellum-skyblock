package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.client.HeadlessScreenTest;
import dev.vellum.client.VellumClient;
import dev.vellum.dungeons.PositionalMessages.Trigger;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeatureControlsTest extends HeadlessScreenTest {
    @Test
    void petHighlightPreviewsArgbAndScrollsOnlyTheHoveredChannel() {
        var settings = VellumClient.chatCopySettings();
        var option = ChatCopyOption.PET_HIGHLIGHT_COLOR;
        var alpha = ChatCopyOption.PET_HIGHLIGHT_ALPHA;
        var master = ChatCopyOption.ACTIVE_PET_HIGHLIGHT;
        int original = settings.get(option);
        int originalAlpha = settings.get(alpha);
        int originalMaster = settings.get(master);
        try {
            when(client.font.width(anyString())).thenAnswer(call -> call.<String>getArgument(0).length() * 6);
            settings.set(option, option.defaultValue());
            settings.set(alpha, alpha.defaultValue());
            settings.set(master, 1);
            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var search = screen.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("pet_highlight_color");
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var field = pane.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            assertFalse(pane.children().stream().filter(StringWidget.class::isInstance)
                    .map(StringWidget.class::cast).anyMatch(widget -> widget.getMessage().getString().equals("#")));
            assertEquals("FF65E0A6", field.getValue());
            var swatch = pane.children().stream().filter(AbstractWidget.class::isInstance)
                    .map(AbstractWidget.class::cast).filter(widget -> widget.getWidth() == 14 && widget.getHeight() == 14)
                    .findFirst().orElseThrow();
            assertFalse(swatch.active);
            assertTrue(swatch.getX() < field.getX());
            var preview = mock(GuiGraphicsExtractor.class);
            swatch.extractRenderState(preview, 0, 0, 0);
            verify(preview).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(0xFF65E0A6));
            field.moveCursorTo(4, false);
            field.deleteChars(1);
            assertEquals("FF65F0A6", field.getValue());
            assertEquals(0x65F0A6, settings.get(option));
            field.insertText("e");
            assertEquals("FF65E0A6", field.getValue());
            field.moveCursorToStart(false);
            field.moveCursorToEnd(true);
            field.insertText("7E4080C0");
            assertEquals(0x7E, settings.get(alpha));
            assertEquals(0x4080C0, settings.get(option));
            swatch.extractRenderState(preview, 0, 0, 0);
            verify(preview).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(0x7E4080C0));

            int red = field.getX() + 17;
            int green = field.getX() + 29;
            int blue = field.getX() + 41;
            int y = field.getY() + 8;
            assertTrue(screen.mouseScrolled(red, y, 0, 1));
            assertEquals("7E4180C0", field.getValue());
            assertTrue(screen.mouseScrolled(green, y, 0, -1));
            assertEquals("7E417FC0", field.getValue());
            assertTrue(screen.mouseScrolled(blue, y, 0, 1));
            assertEquals("7E417FC1", field.getValue());
            assertTrue(screen.mouseScrolled(field.getX() + 5, y, 0, 1));
            assertEquals("7F417FC1", field.getValue());

            field.moveCursorToStart(false);
            field.moveCursorToEnd(true);
            field.insertText("FFFF8040");
            assertEquals(0xFF8040, settings.get(option));
            swatch.extractRenderState(preview, 0, 0, 0);
            verify(preview).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(0xFFFF8040));
            field.moveCursorToStart(false);
            field.moveCursorToEnd(true);
            field.insertText("XYZXYZ");
            assertEquals(0xFF8040, settings.get(option));
            field.insertText("");
            assertEquals("FFFFFFFF", field.getValue());
            assertEquals(0xFFFFFF, settings.get(option));
            swatch.extractRenderState(preview, 0, 0, 0);
            verify(preview).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(0xFFFFFFFF));

            var graphics = mock(GuiGraphicsExtractor.class);
            field.extractRenderState(graphics, 0, 0, 0);
            verify(graphics, atLeastOnce()).text(eq(client.font), any(FormattedCharSequence.class),
                    anyInt(), anyInt(), eq(0xFFFFFFFF), anyBoolean());
            var colors = new ArrayList<Integer>();
            doAnswer(call -> {
                call.<FormattedCharSequence>getArgument(1).accept((index, style, codePoint) -> {
                    if (style.getColor() != null) colors.add(style.getColor().getValue());
                    return true;
                });
                return null;
            }).when(graphics).text(eq(client.font), any(FormattedCharSequence.class), anyInt(), anyInt(),
                    eq(0xFFFFFFFF), anyBoolean());
            field.extractRenderState(graphics, red, y, 0);
            assertEquals(List.of(0xFF7777, 0xFF7777, 0x75ED75, 0x75ED75, 0x80B9FF, 0x80B9FF), colors);
        } finally {
            settings.set(option, original);
            settings.set(alpha, originalAlpha);
            settings.set(master, originalMaster);
        }
    }

    @Test
    void wheelingAFavoriteColorUpdatesTheFocusedCopy() {
        var settings = VellumClient.chatCopySettings();
        var favorites = VellumClient.settingFavorites();
        String key = "screen.vellum.settings.active_pet_highlight.pet_highlight_color";
        var rgb = ChatCopyOption.PET_HIGHLIGHT_COLOR;
        var alpha = ChatCopyOption.PET_HIGHLIGHT_ALPHA;
        var master = ChatCopyOption.ACTIVE_PET_HIGHLIGHT;
        int originalRgb = settings.get(rgb);
        int originalAlpha = settings.get(alpha);
        int originalMaster = settings.get(master);
        boolean alreadyFavorite = favorites.contains(key);
        try {
            when(client.font.width(anyString())).thenAnswer(call -> call.<String>getArgument(0).length() * 6);
            settings.set(rgb, 0x4080C0);
            settings.set(alpha, 0x7E);
            settings.set(master, 1);
            if (!alreadyFavorite) favorites.toggle(key);

            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var fields = pane.children().stream().filter(HexColorField.class::isInstance)
                    .map(HexColorField.class::cast).filter(field -> field.getValue().equals("7E4080C0")).toList();
            assertEquals(2, fields.size());
            var favorite = fields.getFirst();
            var focused = fields.getLast();
            focused.setFocused(true);
            focused.moveCursorTo(6, false);
            assertTrue(favorite.mouseScrolled(favorite.getX() + 17, favorite.getY() + 8, 0, 1));
            assertEquals("7E4180C0", focused.getValue());
            assertEquals(6, focused.getCursorPosition());
            assertTrue(focused.mouseScrolled(focused.getX() + 41, focused.getY() + 8, 0, 1));
            assertEquals("7E4180C1", favorite.getValue());
        } finally {
            settings.set(rgb, originalRgb);
            settings.set(alpha, originalAlpha);
            settings.set(master, originalMaster);
            if (!alreadyFavorite) favorites.toggle(key);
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
