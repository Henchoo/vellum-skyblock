package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.client.CelestiaClient;
import dev.celestia.helditem.HeldItemOption;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LocalSwingMixin {
    @ModifyExpressionValue(method = "getModifiedSwingDuration", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectUtil;getDigSpeedAmplification(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int celestia$removeHasteSwingAmplifier(int amplifier) {
        if ((Object) this instanceof LocalPlayer player && celestia$ignoresHaste()) {
            var conduitPower = player.getEffect(MobEffects.CONDUIT_POWER);
            // Vanilla subtracts 1 + amplifier. Keep the dig-speed branch so Haste
            // still takes precedence over Mining Fatigue without shortening the swing.
            return conduitPower == null ? -1 : conduitPower.getAmplifier();
        }
        return amplifier;
    }

    @Unique
    private static boolean celestia$ignoresHaste() {
        return ChatCopyOption.ITEM_SWING.enabled()
                && CelestiaClient.heldItemSettings().get(HeldItemOption.IGNORE_HASTE) == 1;
    }

    @ModifyReturnValue(method = "getModifiedSwingDuration", at = @At("RETURN"))
    private int celestia$adjustLocalSwingDuration(int duration) {
        if ((Object) this instanceof LocalPlayer && ChatCopyOption.ITEM_SWING.enabled()) {
            int speed = CelestiaClient.heldItemSettings().get(HeldItemOption.SWING_SPEED);
            return HeldItemOption.swingDuration(duration, speed);
        }
        return duration;
    }

    @ModifyReturnValue(method = "getSwingAnimation", at = @At("RETURN"))
    private float celestia$hideSwingAtZeroSpeed(float progress) {
        if ((Object) this instanceof LocalPlayer
                && ChatCopyOption.ITEM_SWING.enabled()
                && CelestiaClient.heldItemSettings().get(HeldItemOption.SWING_SPEED) == 0) {
            return 0.0f;
        }
        return progress;
    }
}
