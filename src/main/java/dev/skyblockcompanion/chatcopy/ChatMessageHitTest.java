package dev.skyblockcompanion.chatcopy;

import dev.skyblockcompanion.client.mixin.ChatComponentAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.util.List;

public final class ChatMessageHitTest {
    private ChatMessageHitTest() {
    }

    public static GuiMessage find(Minecraft client, ChatComponent chat, double mouseX, double mouseY) {
        ChatComponentAccessor access = (ChatComponentAccessor) chat;
        ChatRenderPosition position = (ChatRenderPosition) chat;
        float scale = position.vellum$getRenderedScale();
        if (scale <= 0) {
            return null;
        }

        // Rows are laid out upwards from the bottom captured during focused chat rendering.
        int bottom = position.vellum$getRenderedBottom();
        double y = mouseY / scale;
        int row = (int) Math.ceil((bottom - y) / access.vellum$getLineHeight()) - 1;
        List<GuiMessage.Line> lines = access.vellum$getTrimmedMessages();
        int index = row + access.vellum$getChatScrollbarPos();
        if (row < 0 || row >= chat.getLinesPerPage() || index >= lines.size()) {
            return null;
        }

        GuiMessage.Line line = lines.get(index);
        double x = mouseX / scale - 4;
        return x >= 0 && x < client.font.width(line.content()) ? line.parent() : null;
    }
}
