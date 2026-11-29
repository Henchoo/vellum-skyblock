package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
    @Shadow
    private ChatComponent.DisplayMode displayMode;

    @Inject(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I"), cancellable = true)
    private void vellum$copyChatMessage(MouseButtonEvent event, boolean doubleClick,
                                        CallbackInfoReturnable<Boolean> callback) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT || !event.hasControlDown()
                || event.hasShiftDown() || event.hasAltDown() || !displayMode.foreground
                || SkyBlockCompanionClient.chatCopySettings().get(ChatCopyOption.CTRL_CLICK_COPY) == 0) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        ChatComponent chat = client.gui.hud.getChat();
        ChatComponentAccessor access = (ChatComponentAccessor) chat;
        float scale = client.options.chatScale().get().floatValue();
        if (scale <= 0) {
            return;
        }

        // Match ChatComponent's rendered rows, which are laid out upwards from the chat bottom.
        int bottom = (int) Math.floor((client.getWindow().getGuiScaledHeight() - 40) / scale);
        double y = event.y() / scale;
        int row = (int) Math.ceil((bottom - y) / access.vellum$getLineHeight()) - 1;
        List<GuiMessage.Line> lines = access.vellum$getTrimmedMessages();
        int index = row + access.vellum$getChatScrollbarPos();
        if (row < 0 || row >= chat.getLinesPerPage() || index >= lines.size()) {
            return;
        }

        GuiMessage.Line line = lines.get(index);
        double x = event.x() / scale - 4;
        if (x >= 0 && x < client.font.width(line.content())) {
            client.keyboardHandler.setClipboard(line.parent().content().getString());
            callback.setReturnValue(true);
        }
    }
}
