package dev.celestia.client.mixin;

import dev.celestia.client.SlotLockingClient;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class SlotLockingGameModeMixin {
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void celestia$protectLockedSlots(int containerId, int slot, int button, ContainerInput input,
                                         Player player, CallbackInfo ci) {
        if (player.containerMenu.containerId == containerId && SlotLockingClient.blocksInput(player, slot, button, input)) {
            ci.cancel();
        }
    }

    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void celestia$protectSelectedSlot(LocalPlayer player, boolean all, CallbackInfo ci) {
        if (SlotLockingClient.locked(player.getInventory().getSelectedSlot())) ci.cancel();
    }
}
