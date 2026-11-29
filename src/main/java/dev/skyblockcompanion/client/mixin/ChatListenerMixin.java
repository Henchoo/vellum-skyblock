package dev.skyblockcompanion.client.mixin;

import com.mojang.authlib.GameProfile;
import dev.skyblockcompanion.chat.ChatTimestamp;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatListener.class)
abstract class ChatListenerMixin {
    @Inject(method = "handlePlayerChatMessage", at = @At("HEAD"))
    private void vellum$recordSentTime(PlayerChatMessage message, GameProfile sender, ChatType.Bound type, CallbackInfo ci) {
        ChatTimestamp.sent(message.signature(), message.timeStamp());
    }
}
