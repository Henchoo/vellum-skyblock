package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.celestia.client.CelestiaKeybind;
import dev.celestia.settings.CelestiaKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyBindsScreen.class)
abstract class CelestiaKeybindScreenMixin {
    @ModifyExpressionValue(method = {"lambda$addFooter$0", "extractRenderState"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyMappings:[Lnet/minecraft/client/KeyMapping;"), require = 2)
    private KeyMapping[] celestia$scopeResetAll(KeyMapping[] mappings) {
        return (Object) this instanceof CelestiaKeybindsScreen ? CelestiaKeybind.onlyCelestia(mappings) : mappings;
    }
}
