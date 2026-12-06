package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vellum.client.VellumKeybind;
import dev.vellum.settings.VellumKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyBindsScreen.class)
abstract class VellumKeybindScreenMixin {
    @ModifyExpressionValue(method = {"lambda$addFooter$0", "extractRenderState"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyMappings:[Lnet/minecraft/client/KeyMapping;"), require = 2)
    private KeyMapping[] vellum$scopeResetAll(KeyMapping[] mappings) {
        return (Object) this instanceof VellumKeybindsScreen ? VellumKeybind.onlyVellum(mappings) : mappings;
    }
}
