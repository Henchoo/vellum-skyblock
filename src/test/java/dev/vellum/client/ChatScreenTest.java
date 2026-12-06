package dev.vellum.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vellum.chat.ChatTools;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chatcopy.ChatRenderPosition;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.client.mixin.ChatComponentAccessor;
import dev.vellum.settings.IntegerSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.MouseHandler;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatScreenTest extends HeadlessScreenTest {
    @Test
    void copySearchRecallSwitchTabsAndReopen(@TempDir Path dir) throws ReflectiveOperationException {
        var settings = new IntegerSettings<>(dir.resolve("chat.properties"), ChatCopyOption.class);
        for (var feature : List.of(ChatCopyOption.CHAT, ChatCopyOption.SEARCH, ChatCopyOption.CTRL_CLICK_COPY, ChatCopyOption.TABS)) {
            settings.set(feature, 1);
        }
        try (var config = mockStatic(VellumClient.class)) {
            config.when(VellumClient::chatCopySettings).thenReturn(settings);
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
            when(position.vellum$getRenderedBottom()).thenReturn(100);
            when(position.vellum$getRenderedWidth()).thenReturn(200);
            when(position.vellum$getRenderedScale()).thenReturn(1f);
            when(chat.getLinesPerPage()).thenReturn(10);
            var access = (ChatComponentAccessor) chat;
            when(access.vellum$getLineHeight()).thenReturn(9);
            when(access.vellum$getTrimmedMessages()).thenReturn(List.of(new GuiMessage.Line(message, FormattedCharSequence.EMPTY, true)));

            var screen = new ChatScreen("", false);
            screen.init(400, 250);
            var input = assertInstanceOf(EditBox.class, screen.getFocused());
            screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_MIDDLE), false);
            verifyNoInteractions(client.keyboardHandler);
            assertTrue(screen.mouseClicked(mouse(10, 98, InputConstants.MOUSE_BUTTON_RIGHT), false));
            verify(client.keyboardHandler).setClipboard("Party > Mage: hello");
            var copyKey = VellumKeybind.CHAT_COPY.mapping();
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
