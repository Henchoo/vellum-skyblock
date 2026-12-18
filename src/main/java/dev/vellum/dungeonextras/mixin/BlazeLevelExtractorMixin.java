package dev.vellum.dungeonextras.mixin;

import dev.vellum.dungeonextras.blaze.BlazeOverlapVisual;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
abstract class BlazeLevelExtractorMixin {
    @Inject(method = "extract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractGizmos()V"))
    private void vellum$extractBlazeOverlap(
            DeltaTracker deltaTracker, Camera camera, float partialTick, CallbackInfo ci) {
        if (!BlazeOverlapVisual.enabled()) return;
        try (var collection = ((LevelExtractor) (Object) this).collectPerFrameMainThreadGizmos()) {
            BlazeOverlapVisual.extract(camera, partialTick);
        }
    }
}
