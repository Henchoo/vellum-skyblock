package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.celestia.client.SlotLockingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class SlotLockingKeybindMixin {
    @WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private boolean celestia$protectOffhandSwap(ClientPacketListener connection, Packet<?> packet) {
        if (!(packet instanceof ServerboundPlayerActionPacket action)
                || action.getAction() != ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) return true;
        var player = Minecraft.getInstance().player;
        return !SlotLockingClient.locked(player.getInventory().getSelectedSlot())
                && !SlotLockingClient.locked(Inventory.SLOT_OFFHAND);
    }
}
