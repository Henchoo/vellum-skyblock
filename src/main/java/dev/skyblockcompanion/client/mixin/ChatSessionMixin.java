package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chat.ChatHistory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ChatSessionMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void vellum$join(ClientboundLoginPacket packet, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var chat = mc.gui.hud.getChat();
        ((ChatHistory) chat).vellum$load();
    }
}
