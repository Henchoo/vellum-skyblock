package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.client.VellumClient;
import dev.vellum.helditem.HeldItemOption;
import dev.vellum.settings.IntegerSettings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @WrapMethod(method = "renderItem")
    private void vellum$transformItem(LivingEntity entity, ItemStack item, ItemDisplayContext context,
                                                 PoseStack poses, SubmitNodeCollector collector, int light,
                                                 Operation<Void> original) {
        if (!(entity instanceof LocalPlayer) || !context.firstPerson() || item.isEmpty()) {
            original.call(entity, item, context, poses, collector, light);
            return;
        }

        boolean resizeAndOffset = ChatCopyOption.ITEM_TRANSFORM.enabled()
                && !item.is(Items.MAP) && !item.is(Items.FILLED_MAP);
        if (resizeAndOffset && VellumClient.heldItemSettings().get(HeldItemOption.SCALE) == 0) {
            return;
        }
        poses.pushPose();
        try {
            vellum$applyTransform(poses, resizeAndOffset);
            original.call(entity, item, context, poses, collector, light);
        } finally {
            poses.popPose();
        }
    }

    @WrapMethod(method = "renderMap")
    private void vellum$transformMap(PoseStack poses, SubmitNodeCollector collector, int light,
                                                ItemStack item, Operation<Void> original) {
        poses.pushPose();
        try {
            vellum$applyTransform(poses, false);
            original.call(poses, collector, light, item);
        } finally {
            poses.popPose();
        }
    }

    @Unique
    private static void vellum$applyTransform(PoseStack poses, boolean resizeAndOffset) {
        IntegerSettings<HeldItemOption> settings = VellumClient.heldItemSettings();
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
            poses.mulPose(Axis.YP.rotationDegrees(yaw));
        }
        if (pitch != 0) {
            poses.mulPose(Axis.XP.rotationDegrees(pitch));
        }
        if (roll != 0) {
            poses.mulPose(Axis.ZP.rotationDegrees(roll));
        }
        if (scale != 1.0f) {
            poses.scale(scale, scale, scale);
        }
    }
}
