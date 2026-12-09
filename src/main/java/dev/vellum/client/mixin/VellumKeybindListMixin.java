package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vellum.client.VellumKeybind;
import dev.vellum.settings.VellumKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyBindsList.class)
abstract class VellumKeybindListMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyMappings:[Lnet/minecraft/client/KeyMapping;"))
    private KeyMapping[] vellum$filterRows(KeyMapping[] mappings, KeyBindsScreen screen) {
        return screen instanceof VellumKeybindsScreen ? VellumKeybind.onlyVellum(mappings) : mappings;
    }
}
