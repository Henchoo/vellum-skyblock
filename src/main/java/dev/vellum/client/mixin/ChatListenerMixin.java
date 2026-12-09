package dev.vellum.client.mixin;

import com.mojang.authlib.GameProfile;
import dev.vellum.chat.ChatTimestamp;
import dev.vellum.client.SlayerClient;
import dev.vellum.client.DungeonsClient;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.time.Instant;

@Mixin(ChatListener.class)
abstract class ChatListenerMixin {
    @Inject(method = "logSystemMessage", at = @At("HEAD"))
    private void vellum$observeSlayerChat(Component message, Instant receivedAt, CallbackInfo ci) {
        String text = message.getString();
        SlayerClient.observeChat(text);
        DungeonsClient.observeChat(text);
    }

    @Inject(method = "handlePlayerChatMessage", at = @At("HEAD"))
    private void vellum$recordSentTime(PlayerChatMessage message, GameProfile sender, ChatType.Bound type, CallbackInfo ci) {
        ChatTimestamp.sent(message.signature(), message.timeStamp());
    }
}
