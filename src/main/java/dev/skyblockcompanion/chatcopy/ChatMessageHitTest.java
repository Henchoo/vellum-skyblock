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
        float scale = client.options.chatScale().get().floatValue();
        if (scale <= 0) {
            return null;
        }

        // Match ChatComponent's rendered rows, which are laid out upwards from the chat bottom.
        int bottom = (int) Math.floor((client.getWindow().getGuiScaledHeight() - 40) / scale);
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
