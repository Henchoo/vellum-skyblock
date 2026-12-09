package dev.celestia.client.mixin;

import dev.celestia.chat.ChatHistory;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ChatShutdownMixin {
    @Inject(method = "close", at = @At("HEAD"))
    private void celestia$saveChat(CallbackInfo ci) {
        var gui = ((Minecraft) (Object) this).gui;
        if (gui != null) ((ChatHistory) gui.hud.getChat()).celestia$save();
    }
}
