package dev.celestia.client.mixin;

import dev.celestia.client.DungeonsClient;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonRenderer.class)
abstract class DragonOutlineMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;F)V", at = @At("TAIL"))
    private void celestia$outline(EnderDragon dragon, EnderDragonRenderState state, float partialTick, CallbackInfo ci) {
        int color = DungeonsClient.outline(dragon);
        if (color != 0) state.outlineColor = color;
    }
}
