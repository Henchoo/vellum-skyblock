package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.celestia.client.CelestiaKeybind;
import dev.celestia.settings.CelestiaKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyBindsList.class)
abstract class CelestiaKeybindListMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyMappings:[Lnet/minecraft/client/KeyMapping;"))
    private KeyMapping[] celestia$filterRows(KeyMapping[] mappings, KeyBindsScreen screen) {
        return screen instanceof CelestiaKeybindsScreen ? CelestiaKeybind.onlyCelestia(mappings) : mappings;
    }
}
