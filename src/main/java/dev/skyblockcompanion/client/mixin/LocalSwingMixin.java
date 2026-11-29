package dev.skyblockcompanion.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.helditem.HeldItemOption;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LocalSwingMixin {
    @ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
    private int skyblockCompanion$adjustLocalSwingDuration(int duration) {
        if ((Object) this instanceof LocalPlayer) {
            int speed = SkyBlockCompanionClient.heldItemSettings().get(HeldItemOption.SWING_SPEED);
            return HeldItemOption.swingDuration(duration, speed);
        }
        return duration;
    }
}
