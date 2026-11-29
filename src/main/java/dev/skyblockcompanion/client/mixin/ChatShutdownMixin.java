package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chat.ChatHistory;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ChatShutdownMixin {
    @Inject(method = "close", at = @At("HEAD"))
    private void vellum$saveChat(CallbackInfo ci) {
        var gui = ((Minecraft) (Object) this).gui;
        if (gui != null) ((ChatHistory) gui.hud.getChat()).vellum$save();
    }
}
