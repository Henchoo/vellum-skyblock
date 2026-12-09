package dev.celestia.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.celestia.chat.ChatTimestamp;
import dev.celestia.chat.ChatTools;
import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.chatcopy.ChatMessageHitTest;
import dev.celestia.chatcopy.ChatRenderPosition;
import dev.celestia.chattabs.ChatChannel;
import dev.celestia.client.mixin.ChatComponentAccessor;
import dev.celestia.settings.IntegerSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.chat.ChatAbilities;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ArrayListDeque;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.scores.DisplaySlot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatScreenTest extends HeadlessScreenTest {
    @Test
    void copiesHoveredRowFromExplicitLineBreaksAndFromWidthWrapping(@TempDir Path dir)
            throws ReflectiveOperationException {
        var settings = new IntegerSettings<>(dir.resolve("chat.properties"), ChatCopyOption.class);
        settings.set(ChatCopyOption.CHAT, 1);
        settings.set(ChatCopyOption.CTRL_CLICK_COPY, 1);
        try (var config = mockStatic(CelestiaClient.class)) {
            config.when(CelestiaClient::chatCopySettings).thenReturn(settings);
            when(client.options.chatColors().get()).thenReturn(true);
            when(client.font.getSplitter()).thenReturn(new StringSplitter((codePoint, style) -> 1));
            var connection = mock(ClientPacketListener.class, RETURNS_DEEP_STUBS);
            when(client.getConnection()).thenReturn(connection);
            client.player = mock(LocalPlayer.class);
            field(LocalPlayer.class, client.player, "connection", connection);
            when(client.player.chatAbilities()).thenReturn(ChatAbilities.NO_RESTRICTIONS);
            var chat = mock(ChatComponent.class);
            when(client.gui.hud.getChat()).thenReturn(chat);
            when(chat.getRecentChat()).thenReturn(new ArrayListDeque<>());
            var position = (ChatRenderPosition) chat;
            when(position.celestia$getRenderedBottom()).thenReturn(100);
            when(position.celestia$getRenderedWidth()).thenReturn(200);
            when(position.celestia$getRenderedScale()).thenReturn(1f);
            when(chat.getLinesPerPage()).thenReturn(10);
            var access = (ChatComponentAccessor) chat;
            when(access.celestia$getLineHeight()).thenReturn(9);
            var screen = new ChatScreen("", false);
            screen.init(400, 250);

            var friends = new GuiMessage(12, Component.literal("Friends\n§aAlice\nBob"), null,
                    GuiMessageSource.SYSTEM_SERVER, null);
            ChatTimestamp.remember(friends, Instant.now());
            var friendRows = renderedRows(friends, 40);
            when(access.celestia$getTrimmedMessages()).thenReturn(friendRows);
            var hovered = ChatMessageHitTest.findLine(chat, 10, 89);
            assertSame(friendRows.get(1), hovered);
            assertEquals(friendRows, friendRows.stream().filter(row ->
                    ChatMessageHitTest.sameCopyTarget(row, hovered, ChatCopyOption.COPY_SINGLE_LINE.enabled())).toList());
            assertTrue(screen.mouseClicked(mouse(10, 89, InputConstants.MOUSE_BUTTON_RIGHT), false));
            verify(client.keyboardHandler).setClipboard("Friends\nAlice\nBob");

            settings.set(ChatCopyOption.COPY_SINGLE_LINE, 1);
            assertEquals(List.of(hovered), friendRows.stream().filter(row ->
                    ChatMessageHitTest.sameCopyTarget(row, hovered, ChatCopyOption.COPY_SINGLE_LINE.enabled())).toList());
            var offChat = ChatMessageHitTest.findLine(chat, 250, 89);
            assertTrue(friendRows.stream().noneMatch(row -> ChatMessageHitTest.sameCopyTarget(row, offChat, true)));
            assertTrue(screen.mouseClicked(mouse(10, 89, InputConstants.MOUSE_BUTTON_RIGHT), false));
            verify(client.keyboardHandler).setClipboard("Alice");
            assertTrue(screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_RIGHT), true));
            verify(client.keyboardHandler).setClipboard("Bob");
            assertTrue(screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_RIGHT), true));
            verify(client.keyboardHandler).setClipboard(argThat(text -> text.startsWith("[") && text.endsWith("] Bob")));

            var player = new GuiMessage(13, Component.literal("Mage: I sent a long message"), null,
                    GuiMessageSource.PLAYER, null);
            var playerRows = renderedRows(player, 13);
            when(access.celestia$getTrimmedMessages()).thenReturn(playerRows);
            var binding = CelestiaKeybind.CHAT_COPY.mapping();
            try {
                binding.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
                var mouse = mock(MouseHandler.class);
                field(net.minecraft.client.Minecraft.class, client, "mouseHandler", mouse);
                when(mouse.getScaledXPos(client.getWindow())).thenReturn(10.0);
                when(mouse.getScaledYPos(client.getWindow())).thenReturn(98.0);
                var press = new KeyEvent(InputConstants.KEY_K, 'k', 0);
                assertTrue(screen.keyPressed(press));
                verify(client.keyboardHandler).setClipboard("message");
                assertTrue(screen.keyReleased(press));
                settings.set(ChatCopyOption.COPY_SINGLE_LINE, 0);
                assertTrue(screen.keyPressed(press));
                verify(client.keyboardHandler).setClipboard("Mage: I sent a long message");
                screen.keyReleased(press);
            } finally {
                binding.setKey(binding.getDefaultKey());
                screen.removed();
            }
        }
    }

    private List<GuiMessage.Line> renderedRows(GuiMessage message, int width) {
        var lines = message.splitLines(client.font, width);
        var rows = new ArrayList<GuiMessage.Line>();
        for (int i = lines.size() - 1; i >= 0; i--) {
            rows.add(new GuiMessage.Line(message, lines.get(i), i == lines.size() - 1));
        }
        return rows;
    }

    @Test
    void copySearchRecallSwitchTabsAndReopen(@TempDir Path dir) throws ReflectiveOperationException {
        var settings = new IntegerSettings<>(dir.resolve("chat.properties"), ChatCopyOption.class);
        for (var feature : List.of(ChatCopyOption.CHAT, ChatCopyOption.SEARCH, ChatCopyOption.CTRL_CLICK_COPY, ChatCopyOption.TABS)) {
            settings.set(feature, 1);
        }
        try (var config = mockStatic(CelestiaClient.class)) {
            config.when(CelestiaClient::chatCopySettings).thenReturn(settings);
            var connection = mock(ClientPacketListener.class, RETURNS_DEEP_STUBS);
            when(connection.getServerData()).thenReturn(new ServerData("Fixture", "mc.hypixel.net", ServerData.Type.OTHER));
            when(client.getConnection()).thenReturn(connection);
            client.level = mock(ClientLevel.class, RETURNS_DEEP_STUBS);
            when(client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR).getDisplayName())
                    .thenReturn(Component.literal("SKYBLOCK"));
            client.player = mock(LocalPlayer.class);
            field(LocalPlayer.class, client.player, "connection", connection);
            when(client.player.chatAbilities()).thenReturn(ChatAbilities.NO_RESTRICTIONS);
            when(client.options.chatWidth().get()).thenReturn(1.0);
            var chat = mock(ChatComponent.class);
            when(client.gui.hud.getChat()).thenReturn(chat);
            var sent = new ArrayListDeque<String>();
            sent.add("previous");
            when(chat.getRecentChat()).thenReturn(sent);
            var message = new GuiMessage(12, Component.literal("Party > Mage: hello"), null, GuiMessageSource.SYSTEM_SERVER, null);
            var position = (ChatRenderPosition) chat;
            when(position.celestia$getRenderedBottom()).thenReturn(100);
            when(position.celestia$getRenderedWidth()).thenReturn(200);
            when(position.celestia$getRenderedScale()).thenReturn(1f);
            when(chat.getLinesPerPage()).thenReturn(10);
            var access = (ChatComponentAccessor) chat;
            when(access.celestia$getLineHeight()).thenReturn(9);
            when(access.celestia$getTrimmedMessages()).thenReturn(List.of(new GuiMessage.Line(message, FormattedCharSequence.EMPTY, true)));

            var screen = new ChatScreen("", false);
            screen.init(400, 250);
            var input = assertInstanceOf(EditBox.class, screen.getFocused());
            screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_MIDDLE), false);
            verifyNoInteractions(client.keyboardHandler);
            assertTrue(screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_RIGHT), false));
            verify(client.keyboardHandler).setClipboard("Party > Mage: hello");
            var copyKey = CelestiaKeybind.CHAT_COPY.mapping();
            try {
                copyKey.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
                var mouse = mock(MouseHandler.class);
                field(net.minecraft.client.Minecraft.class, client, "mouseHandler", mouse);
                when(mouse.getScaledXPos(client.getWindow())).thenReturn(10.0);
                when(mouse.getScaledYPos(client.getWindow())).thenReturn(98.0);
                screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_RIGHT), false);
                verify(client.keyboardHandler, times(1)).setClipboard("Party > Mage: hello");
                var press = new KeyEvent(InputConstants.KEY_K, 'k', 0);
                assertTrue(screen.keyPressed(press));
                assertTrue(screen.charTyped(new CharacterEvent('k')));
                assertEquals("", input.getValue());
                assertTrue(screen.keyPressed(press));
                verify(client.keyboardHandler, times(2)).setClipboard("Party > Mage: hello");
                assertTrue(screen.keyReleased(press));
                assertTrue(screen.keyPressed(press));
                verify(client.keyboardHandler, times(3)).setClipboard("Party > Mage: hello");
                screen.keyReleased(press);
            } finally {
                copyKey.setKey(copyKey.getDefaultKey());
            }

            var search = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                    .filter(box -> box != input).findFirst().orElseThrow();
            click(screen, search);
            screen.charTyped(new CharacterEvent('x'));
            assertEquals("x", search.getValue());
            assertFalse(ChatTools.matches(message.content()));
            screen.keyPressed(key(InputConstants.KEY_NUMPADENTER));
            assertSame(input, screen.getFocused());
            screen.keyPressed(key(InputConstants.KEY_UP));
            assertEquals("previous", input.getValue());
            screen.keyPressed(key(InputConstants.KEY_DOWN));
            assertEquals("", input.getValue());
            var party = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(button -> button.getMessage().getString().equals("Party")).findFirst().orElseThrow();
            click(screen, party);
            assertEquals(ChatChannel.PARTY, SkyBlockChatTabs.selected());
            assertSame(input, screen.getFocused());
            screen.charTyped(new CharacterEvent('y'));
            screen.keyPressed(key(InputConstants.KEY_RETURN));
            verify(connection).sendCommand("pchat y");
            screen.clearFocus();
            screen.removed();
            var reopened = new ChatScreen("", false);
            reopened.init(400, 250);
            assertTrue(ChatTools.matches(message.content()));
            assertTrue(reopened.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).allMatch(box -> box.getValue().isEmpty()));
        } finally {
            ChatTools.setFilter("");
            when(client.getConnection()).thenReturn(null);
            SkyBlockChatTabs.update(client);
        }
    }
}
