package dev.celestia.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class SlotLockingClientTest extends HeadlessScreenTest {
    @Test
    void protectsLockedDestinationAndAllowsQuickMoveOutOfPlayerInventory() {
        var player = mock(Player.class);
        var inventory = new Inventory(player, new EntityEquipment());
        when(player.getInventory()).thenReturn(inventory);
        var chest = new SimpleContainer(27);
        var menu = ChestMenu.threeRows(1, inventory, chest);
        player.containerMenu = menu;
        var stone = Holder.direct(Items.STONE,
                DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build());
        chest.setItem(0, new ItemStack(stone));
        inventory.setItem(9, new ItemStack(stone));
        inventory.setItem(0, new ItemStack(stone));
        int firstInventorySlot = 27;
        int firstHotbarSlot = 54;

        assertTrue(SlotLockingClient.blocksInput(player, 0, 0, ContainerInput.QUICK_MOVE, slot -> slot == 0));
        assertFalse(SlotLockingClient.blocksInput(
                player, firstInventorySlot, 0, ContainerInput.QUICK_MOVE, slot -> slot == 0));
        assertTrue(SlotLockingClient.blocksInput(
                player, firstHotbarSlot, 0, ContainerInput.QUICK_MOVE, slot -> slot == 0));
        assertTrue(SlotLockingClient.blocksInput(player, 0, 0, ContainerInput.SWAP, slot -> slot == 0));

        menu.setCarried(new ItemStack(stone));
        assertTrue(SlotLockingClient.blocksInput(
                player, firstInventorySlot, 0, ContainerInput.PICKUP_ALL, slot -> slot == 0));
    }
}
