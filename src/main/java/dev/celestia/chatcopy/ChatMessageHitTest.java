package dev.celestia.chatcopy;

import dev.celestia.client.mixin.ChatComponentAccessor;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.util.List;

public final class ChatMessageHitTest {
    private ChatMessageHitTest() {
    }

    public static boolean sameCopyTarget(GuiMessage.Line line, GuiMessage.Line target, boolean singleLine) {
        return target != null && (singleLine ? line == target : line.parent() == target.parent());
    }

    public static GuiMessage find(ChatComponent chat, double mouseX, double mouseY) {
        var line = findLine(chat, mouseX, mouseY);
        return line == null ? null : line.parent();
    }

    public static GuiMessage.Line findLine(ChatComponent chat, double mouseX, double mouseY) {
        ChatComponentAccessor access = (ChatComponentAccessor) chat;
        ChatRenderPosition position = (ChatRenderPosition) chat;
        float scale = position.celestia$getRenderedScale();
        if (scale <= 0) {
            return null;
        }

        // The row background spans -4 to width + 8, with the chat origin translated 4 pixels right.
        double x = mouseX / scale;
        if (x < 0 || x >= position.celestia$getRenderedWidth() + 12) {
            return null;
        }

        // Rows are laid out upwards from the bottom captured during focused chat rendering.
        int bottom = position.celestia$getRenderedBottom();
        double y = mouseY / scale;
        int row = (int) Math.ceil((bottom - y) / access.celestia$getLineHeight()) - 1;
        List<GuiMessage.Line> lines = access.celestia$getTrimmedMessages();
        int index = row + access.celestia$getChatScrollbarPos();
        if (row < 0 || row >= chat.getLinesPerPage() || index >= lines.size()) {
            return null;
        }

        return lines.get(index);
    }
}
