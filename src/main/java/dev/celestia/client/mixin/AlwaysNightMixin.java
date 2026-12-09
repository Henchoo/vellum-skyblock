package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.celestia.alwaysnight.MidnightClock;
import dev.celestia.chatcopy.ChatCopyOption;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class AlwaysNightMixin {
    @ModifyArg(method = "addTimelineLayerForAttribute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/timeline/Timeline;createTrackSampler(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/world/clock/ClockManager;)Lnet/minecraft/world/timeline/AttributeTrackSampler;"),
            index = 1)
    private ClockManager celestia$useMidnightForRendering(ClockManager clockManager,
            @Local(argsOnly = true) Holder<Timeline> timeline,
            @Local(argsOnly = true) EnvironmentAttribute<?> attribute) {
        if (!(clockManager instanceof ClientClockManager) || !timeline.is(Timelines.OVERWORLD_DAY)) {
            return clockManager;
        }
        var id = BuiltInRegistries.ENVIRONMENT_ATTRIBUTE.getKey(attribute);
        if (id == null || !id.getPath().startsWith("visual/")) {
            return clockManager;
        }
        return clock -> ChatCopyOption.ALWAYS_NIGHT.enabled() ? MidnightClock.INSTANCE : clockManager.getInstance(clock);
    }
}
