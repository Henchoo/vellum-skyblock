package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.client.SkyBlockChatTabs;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ChatTabsScopeMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void vellum$updateChatScope(CallbackInfo ci) {
        SkyBlockChatTabs.update((Minecraft) (Object) this);
    }
}
