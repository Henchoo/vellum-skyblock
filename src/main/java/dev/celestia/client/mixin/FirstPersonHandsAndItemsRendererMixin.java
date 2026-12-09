package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.client.CelestiaClient;
import dev.celestia.helditem.HeldItemOption;
import dev.celestia.settings.IntegerSettings;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsAndItemsRendererMixin {
    // Vanilla submits crossbows and other held models at separate sites, after animating the arm.
    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"), require = 2)
    private void celestia$transformItem(ItemStackRenderState model, PoseStack poses, SubmitNodeCollector collector,
                                      int light, int overlay, int outline, Operation<Void> original,
                                      @Local(argsOnly = true) ItemStack item) {
        boolean resizeAndOffset = ChatCopyOption.ITEM_TRANSFORM.enabled()
                && !item.is(Items.MAP) && !item.is(Items.FILLED_MAP);
        if (resizeAndOffset && CelestiaClient.heldItemSettings().get(HeldItemOption.SCALE) == 0) {
            return;
        }
        poses.pushPose();
        try {
            celestia$applyTransform(poses, resizeAndOffset);
            original.call(model, poses, collector, light, overlay, outline);
        } finally {
            poses.popPose();
        }
    }

    @WrapMethod(method = "renderMap")
    private void celestia$transformMap(PoseStack poses, SubmitNodeCollector collector, int light,
                                     ItemStack item, boolean mainHand, FirstPersonHandsAndItemsRenderState state,
                                     Operation<Void> original) {
        poses.pushPose();
        try {
            celestia$applyTransform(poses, false);
            original.call(poses, collector, light, item, mainHand, state);
        } finally {
            poses.popPose();
        }
    }

    @Unique
    private static void celestia$applyTransform(PoseStack poses, boolean resizeAndOffset) {
        IntegerSettings<HeldItemOption> settings = CelestiaClient.heldItemSettings();
        float x = resizeAndOffset ? settings.get(HeldItemOption.X) / 100.0f : 0.0f;
        float y = resizeAndOffset ? settings.get(HeldItemOption.Y) / 100.0f : 0.0f;
        float z = resizeAndOffset ? settings.get(HeldItemOption.Z) / 100.0f : 0.0f;
        int yaw = ChatCopyOption.ITEM_ROTATION.enabled() ? settings.get(HeldItemOption.YAW) : 0;
        int pitch = ChatCopyOption.ITEM_ROTATION.enabled() ? settings.get(HeldItemOption.PITCH) : 0;
        int roll = ChatCopyOption.ITEM_ROTATION.enabled() ? settings.get(HeldItemOption.ROLL) : 0;
        float scale = resizeAndOffset ? settings.get(HeldItemOption.SCALE) / 100.0f : 1.0f;

        if (x != 0.0f || y != 0.0f || z != 0.0f) {
            // The renderer applies the model-view matrix to submitted hand poses.
            Vector3f poseOffset = new Matrix4f(RenderSystem.getModelViewStack()).invert()
                    .transformDirection(x, y, z, new Vector3f());
            poses.last().pose().translateLocal(poseOffset);
        }
        if (yaw != 0) {
            poses.rotateDegrees(Axis.YP, yaw);
        }
        if (pitch != 0) {
            poses.rotateDegrees(Axis.XP, pitch);
        }
        if (roll != 0) {
            poses.rotateDegrees(Axis.ZP, roll);
        }
        if (scale != 1.0f) {
            poses.scale(scale, scale, scale);
        }
    }
}
