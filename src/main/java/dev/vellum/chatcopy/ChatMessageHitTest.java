package dev.vellum.chatcopy;

import dev.vellum.client.mixin.ChatComponentAccessor;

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
        float scale = position.vellum$getRenderedScale();
        if (scale <= 0) {
            return null;
        }

        // The row background spans -4 to width + 8, with the chat origin translated 4 pixels right.
        double x = mouseX / scale;
        if (x < 0 || x >= position.vellum$getRenderedWidth() + 12) {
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

        return lines.get(index);
    }
}
