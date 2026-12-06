package dev.vellum.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenInvoker {
    @Accessor("hoveredSlot")
    Slot vellum$hoveredSlot();

    @Invoker("getHoveredSlot")
    Slot vellum$getHoveredSlot(double mouseX, double mouseY);
}
