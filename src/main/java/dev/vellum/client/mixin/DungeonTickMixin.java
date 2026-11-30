package dev.vellum.client.mixin;

import dev.vellum.client.DungeonsClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class DungeonTickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void vellum$drawWaypoints(CallbackInfo ci) {
        DungeonsClient.tick((Minecraft) (Object) this);
    }
}
