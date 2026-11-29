package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chatcopy.ChatClipboardText;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.chatcopy.ChatMessageHitTest;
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

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
    @Shadow
    private ChatComponent.DisplayMode displayMode;

    @Inject(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I"), cancellable = true)
    private void vellum$copyChatMessage(MouseButtonEvent event, boolean doubleClick,
                                        CallbackInfoReturnable<Boolean> callback) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT || !event.hasControlDown()
                || event.hasShiftDown() || event.hasAltDown() || !displayMode.foreground
                || SkyBlockCompanionClient.chatCopySettings().get(ChatCopyOption.CTRL_CLICK_COPY) == 0) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        GuiMessage message = ChatMessageHitTest.find(client, client.gui.hud.getChat(), event.x(), event.y());
        if (message != null) {
            client.keyboardHandler.setClipboard(ChatClipboardText.fromMessage(message.content()));
            callback.setReturnValue(true);
        }
    }
}
