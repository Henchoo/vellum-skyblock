package dev.celestia.client.mixin;

import com.mojang.authlib.GameProfile;
import dev.celestia.chat.ChatTimestamp;
import dev.celestia.client.SlayerClient;
import dev.celestia.client.DungeonsClient;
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
    private void celestia$observeSlayerChat(Component message, Instant receivedAt, CallbackInfo ci) {
        String text = message.getString();
        SlayerClient.observeChat(text);
        DungeonsClient.observeChat(text);
    }

    @Inject(method = "handlePlayerChatMessage", at = @At("HEAD"))
    private void celestia$recordSentTime(PlayerChatMessage message, GameProfile sender, ChatType.Bound type, CallbackInfo ci) {
        ChatTimestamp.sent(message.signature(), message.timeStamp());
    }
}
