package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.vellum.settings.VellumKeybindsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSelectionList.class)
abstract class VellumKeybindListBackgroundMixin {
    @WrapWithCondition(method = "extractWidgetRenderState", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;extractListBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;extractListSeparators(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    })
    private boolean vellum$useVanillaBackground(AbstractSelectionList<?> list, GuiGraphicsExtractor graphics) {
        return !(list instanceof KeyBindsList && Minecraft.getInstance().gui.screen() instanceof VellumKeybindsScreen);
    }
}
