package dev.skyblockcompanion.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.skyblockcompanion.client.InventoryPreview;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.modelscale.ModelScales.Target;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Npc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void skyblockCompanion$hideZeroScaleModel(LivingEntityRenderState state, PoseStack poses,
                                                      SubmitNodeCollector collector, CameraRenderState camera,
                                                      CallbackInfo callback) {
        if (state.scale == 0.0f) {
            callback.cancel();
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void skyblockCompanion$scaleModel(LivingEntity entity, LivingEntityRenderState state,
                                             float partialTick, CallbackInfo callback) {
        // Inventory uses the vanilla scale to normalize the preview bounds.
        if (InventoryPreview.isExtracting(entity)) {
            return;
        }
        Target target;
        if (entity instanceof LocalPlayer) {
            target = Target.SELF;
        } else if (entity instanceof RemotePlayer) {
            // Hypixel player-shaped NPCs can use version-2 profile UUIDs.
            target = entity.getUUID().version() == 2 ? Target.NPCS : Target.PLAYERS;
        } else if (entity instanceof Npc) {
            target = Target.NPCS;
        } else {
            return;
        }
        if (!ChatCopyOption.PLAYER_SIZING.enabled()) return;
        state.scale *= SkyBlockCompanionClient.modelScales().get(target) / 100.0f;
    }
}
