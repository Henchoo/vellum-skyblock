package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.vellum.settings.VellumKeybindsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Button.Plain.class)
abstract class VellumKeybindButtonMixin {
    @WrapWithCondition(method = "extractContents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/Button$Plain;extractDefaultSprite(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private boolean vellum$useVanillaSprite(Button.Plain button, GuiGraphicsExtractor graphics) {
        if (Minecraft.getInstance().gui.screen() instanceof VellumKeybindsScreen) {
            VellumKeybindsScreen.drawButtonSprite(graphics, button);
            return false;
        }
        return true;
    }
}
