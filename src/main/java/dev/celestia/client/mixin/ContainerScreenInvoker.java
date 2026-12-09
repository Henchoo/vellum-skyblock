package dev.celestia.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenInvoker {
    @Accessor("hoveredSlot")
    Slot celestia$hoveredSlot();

    @Invoker("getHoveredSlot")
    Slot celestia$getHoveredSlot(double mouseX, double mouseY);
}
