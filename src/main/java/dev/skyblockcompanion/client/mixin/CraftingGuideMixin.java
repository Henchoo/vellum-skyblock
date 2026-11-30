package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.client.SkyBlockCraftingGuide;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class CraftingGuideMixin {
    @Inject(method = "extractSlots", at = @At("RETURN"))
    private void vellum$drawCraftingGuide(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if ((Object) this instanceof ContainerScreen screen) {
            SkyBlockCraftingGuide.draw(screen, graphics);
        }
    }
}
