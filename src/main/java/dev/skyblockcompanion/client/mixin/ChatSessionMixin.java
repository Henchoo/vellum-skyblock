package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.chat.ChatHistory;
import dev.skyblockcompanion.chat.ChatTools;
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
        if (!ChatCopyOption.SESSION_SEPARATORS.enabled()) return;
        var server = mc.getCurrentServer();
        var local = mc.getSingleplayerServer();
        String label = local != null ? local.getWorldData().getLevelName() : server != null ? server.name : "Multiplayer";
        chat.addClientSystemMessage(ChatTools.separator(label));
    }
}
