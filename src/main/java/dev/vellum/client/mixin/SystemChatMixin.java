package dev.vellum.client.mixin;

import dev.vellum.client.BurrowClient;
import dev.vellum.client.MiningFiestaClient;
import dev.vellum.client.PositionalMessagesClient;
import dev.vellum.client.SkyBlockLevelClient;
import dev.vellum.client.SlayerClient;
import dev.vellum.client.VellumClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class SystemChatMixin {
    // Read the server message before chat mods can hide it or add a repeat count.
    @Inject(method = "handleSystemChat", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void vellum$observeSystemChat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        String text = packet.content().getString();
        BurrowClient.observeChat(text);
        if (!packet.overlay()) {
            MiningFiestaClient.observeChat(packet.content());
            SkyBlockLevelClient.observeChat(text);
            PositionalMessagesClient.observeChat(text);
            SlayerClient.observeDropChat(packet.content());
            VellumClient.observePartyCommands(text);
        }
    }
}
