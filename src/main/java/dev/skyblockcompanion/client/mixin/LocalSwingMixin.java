package dev.skyblockcompanion.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.helditem.HeldItemOption;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LocalSwingMixin {
    @ModifyExpressionValue(method = "getCurrentSwingDuration", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectUtil;hasDigSpeed(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean skyblockCompanion$ignoreHasteForSwing(boolean hasDigSpeed) {
        if ((Object) this instanceof LocalPlayer player && skyblockCompanion$ignoresHaste()) {
            return player.hasEffect(MobEffects.CONDUIT_POWER);
        }
        return hasDigSpeed;
    }

    @ModifyExpressionValue(method = "getCurrentSwingDuration", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectUtil;getDigSpeedAmplification(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int skyblockCompanion$useConduitSwingAmplifier(int amplifier) {
        if ((Object) this instanceof LocalPlayer player && skyblockCompanion$ignoresHaste()) {
            var conduitPower = player.getEffect(MobEffects.CONDUIT_POWER);
            return conduitPower == null ? 0 : conduitPower.getAmplifier();
        }
        return amplifier;
    }

    @Unique
    private static boolean skyblockCompanion$ignoresHaste() {
        return ChatCopyOption.ITEM_SWING.enabled()
                && SkyBlockCompanionClient.heldItemSettings().get(HeldItemOption.IGNORE_HASTE) == 1;
    }

    @ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
    private int skyblockCompanion$adjustLocalSwingDuration(int duration) {
        if ((Object) this instanceof LocalPlayer && ChatCopyOption.ITEM_SWING.enabled()) {
            int speed = SkyBlockCompanionClient.heldItemSettings().get(HeldItemOption.SWING_SPEED);
            return HeldItemOption.swingDuration(duration, speed);
        }
        return duration;
    }

    @ModifyReturnValue(method = "getAttackAnim", at = @At("RETURN"))
    private float skyblockCompanion$hideSwingAtZeroSpeed(float progress) {
        if ((Object) this instanceof LocalPlayer
                && ChatCopyOption.ITEM_SWING.enabled()
                && SkyBlockCompanionClient.heldItemSettings().get(HeldItemOption.SWING_SPEED) == 0) {
            return 0.0f;
        }
        return progress;
    }
}
