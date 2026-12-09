package dev.celestia.client.mixin;

import dev.celestia.chat.ChatHistory;
import dev.celestia.client.BurrowClient;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class ChatDisconnectMixin {
    @Inject(method = "onDisconnected", at = @At("HEAD"))
    private void celestia$pauseBurrowTracking(CallbackInfo ci) {
        BurrowClient.pause();
    }

    @Redirect(method = "onDisconnected", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;clearMessages(Z)V"))
    private void celestia$keepHistory(ChatComponent chat, boolean clearSent) {
        net.minecraft.client.Minecraft.getInstance().gui.chatListener().flushQueue();
        ((ChatHistory) chat).celestia$save();
        chat.resetChatScroll();
    }
}
