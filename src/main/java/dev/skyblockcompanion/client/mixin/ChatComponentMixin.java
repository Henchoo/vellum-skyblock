package dev.skyblockcompanion.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.chatcopy.ChatMessageHitTest;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
    @ModifyExpressionValue(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/ARGB;black(F)I"))
    private static int vellum$highlightHoveredMessage(int background, @Local(argsOnly = true) GuiMessage.Line line) {
        Minecraft client = Minecraft.getInstance();
        ChatComponent chat = client.gui.hud.getChat();
        if (!chat.isChatFocused() || !client.hasControlDown() || client.hasShiftDown() || client.hasAltDown()
                || SkyBlockCompanionClient.chatCopySettings().get(ChatCopyOption.CTRL_CLICK_COPY) == 0) {
            return background;
        }

        var window = client.getWindow();
        GuiMessage hovered = ChatMessageHitTest.find(client, chat,
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        // Wrapped lines share the same parent, so all visible rows of the message get the same tint.
        return hovered == line.parent() ? 0xC0365678 : background;
    }
}
