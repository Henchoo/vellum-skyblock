package dev.celestia.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.celestia.client.SlotLockingClient;
import dev.celestia.client.CelestiaKeybind;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
abstract class SlotLockingScreenMixin {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected abstract void slotClicked(Slot slot, int slotId, int button, ContainerInput input);
    @Unique private static final int[] CELESTIA_BIND_COLORS = {0xFF62CFFF, 0xFF65E0A6, 0xFFE58AFF,
            0xFFFFA16A, 0xFFE2EC77, 0xFF8CA1FF, 0xFFFF8CBA, 0xFF85EFEF, 0xFFD2AC88};
    @Unique private final Set<Integer> celestia$consumedButtons = new HashSet<>();

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void celestia$handleSlotGesture(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> ci) {
        celestia$consumedButtons.remove(event.button());
        if (!SlotLockingClient.enabled()) return;
        var client = Minecraft.getInstance();
        var slot = ((ContainerScreenInvoker) this).celestia$getHoveredSlot(event.x(), event.y());
        int index = SlotLockingClient.index(client.player, slot);
        boolean inventory = (Object) this instanceof InventoryScreen;
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;

        if (SlotLockingClient.editing()) {
            boolean binding = inventory && SlotLockingClient.bindingEnabled();
            SlotLockingClient.editClick(binding && (left || right) ? index : -1, right);
            if (!binding) return;
        } else if (inventory && SlotLockingClient.bindingEnabled() && left && index >= 0 && menu.getCarried().isEmpty()
                && CelestiaKeybind.SLOT_SWAP.held() && SlotLockingClient.rules().partner(index) >= 0) {
            var swap = SlotLockingClient.rules().swap(index, SlotLockingClient.lockingEnabled());
            if (swap != null) {
                for (Slot candidate : menu.slots) {
                    if (SlotLockingClient.index(client.player, candidate) == swap.inventory()) {
                        slotClicked(candidate, candidate.index, swap.hotbar(), ContainerInput.SWAP);
                        break;
                    }
                }
            }
        } else {
            return;
        }

        celestia$consumedButtons.add(event.button());
        ci.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void celestia$consumeSlotGestureRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> ci) {
        if (celestia$consumedButtons.remove(event.button())) ci.setReturnValue(true);
    }

    @Inject(method = "shouldAddSlotToQuickCraft", at = @At("HEAD"), cancellable = true)
    private void celestia$skipLockedDragTarget(Slot slot, ItemStack carried, CallbackInfoReturnable<Boolean> ci) {
        if (SlotLockingClient.locked(SlotLockingClient.index(Minecraft.getInstance().player, slot))) {
            ci.setReturnValue(false);
        }
    }

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void celestia$markManagedSlots(GuiGraphicsExtractor graphics, Slot slot, int x, int y, CallbackInfo ci) {
        if (!SlotLockingClient.enabled()) return;
        int index = SlotLockingClient.index(Minecraft.getInstance().player, slot);
        if (index < 0) return;
        if (SlotLockingClient.locked(index)) {
            graphics.outline(slot.x, slot.y, 16, 16, 0xFFFF6565);
        } else if (index == SlotLockingClient.selected()) {
            graphics.outline(slot.x, slot.y, 16, 16, 0xFFFFD271);
        } else if ((Object) this instanceof InventoryScreen && SlotLockingClient.bindingEnabled()) {
            int partner = SlotLockingClient.rules().partner(index);
            if (partner >= 0) graphics.outline(slot.x, slot.y, 16, 16, CELESTIA_BIND_COLORS[Math.min(index, partner)]);
        }
    }
}
