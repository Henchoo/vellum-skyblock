package dev.vellum.dungeonextras.mixin;

import dev.vellum.dungeonextras.DungeonExtrasSettings;
import dev.vellum.dungeonextras.blaze.BlazeOverlapVisual;
import dev.vellum.dungeonextras.dungeons.DungeonRngMeter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class DungeonSystemChatMixin {
    @Inject(method = "handleSystemChat", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void vellum$observeDungeonChat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        if (packet.overlay()) return;
        String message = packet.content().getString();
        BlazeOverlapVisual.observeSystemChat(message);
        if (DungeonExtrasSettings.RNG_METER.value().getAsInt() == 0) return;
        var notice = DungeonRngMeter.parse(message);
        if (notice == null) return;
        var hud = Minecraft.getInstance().gui.hud;
        hud.setSubtitle(Component.literal(notice.item() + " · " + notice.floor()).withStyle(ChatFormatting.GOLD));
        hud.setTitle(Component.literal("RNG METER!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
    }
}
