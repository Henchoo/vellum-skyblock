package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.chat.ChatHistory;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Hud.class)
abstract class ChatDisconnectMixin {
    @Redirect(method = "onDisconnected", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;clearMessages(Z)V"))
    private void vellum$keepHistory(ChatComponent chat, boolean clearSent) {
        if (!ChatCopyOption.PERSISTENT_HISTORY.enabled()) {
            chat.clearMessages(clearSent);
            return;
        }
        net.minecraft.client.Minecraft.getInstance().gui.chatListener().flushQueue();
        ((ChatHistory) chat).vellum$save();
        chat.resetChatScroll();
    }
}
