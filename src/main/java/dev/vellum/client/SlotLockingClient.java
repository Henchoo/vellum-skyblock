package dev.vellum.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.client.mixin.ContainerScreenInvoker;
import dev.vellum.slotlocking.SlotEdit;
import dev.vellum.slotlocking.SlotRules;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.function.IntPredicate;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SlotLockingClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(SlotLockingClient.class);
    private static SlotEdit edit;
    private static Path path;
    private static Properties data;
    private static SlotRules rules;

    private SlotLockingClient() {}

    static void register() {
        // Fabric registers mappings before Minecraft constructs its Options.
        if (Minecraft.getInstance() == null) return;
        var key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vellum.slot_edit", InputConstants.KEY_L, KeyMapping.Category.INVENTORY));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>) || screen instanceof CreativeModeInventoryScreen) return;
            edit = new SlotEdit();
            SlotEdit gesture = edit;
            ScreenEvents.remove(screen).register(removed -> {
                if (edit == gesture) edit = null;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((target, event) -> {
                if (!enabled() || !key.matches(event) || target.getFocused() instanceof EditBox) return true;
                if (!(target instanceof InventoryScreen)
                        && index(client.player, ((ContainerScreenInvoker) target).vellum$hoveredSlot()) < 0) return true;
                gesture.press(System.nanoTime() / 1_000_000);
                return false;
            });
            ScreenKeyboardEvents.allowKeyRelease(screen).register((target, event) -> {
                if (!key.matches(event) || !gesture.held()) return true;
                var slot = ((ContainerScreenInvoker) target).vellum$hoveredSlot();
                release(gesture, index(client.player, slot));
                return false;
            });
            ScreenMouseEvents.allowMouseClick(screen).register((target, event) -> {
                if (!enabled() || !key.matchesMouse(event)) return true;
                var slot = ((ContainerScreenInvoker) target).vellum$getHoveredSlot(event.x(), event.y());
                if (index(client.player, slot) < 0) return true;
                gesture.press(System.nanoTime() / 1_000_000);
                return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((target, event) -> {
                if (!key.matchesMouse(event) || !gesture.held()) return true;
                var slot = ((ContainerScreenInvoker) target).vellum$getHoveredSlot(event.x(), event.y());
                release(gesture, index(client.player, slot));
                return false;
            });
        });
    }

    public static boolean enabled() {
        return ChatCopyOption.SLOT_LOCKING.enabled();
    }

    public static boolean editing() {
        return enabled() && edit != null && edit.held();
    }

    public static int selected() {
        return editing() ? edit.source() : -1;
    }

    private static void release(SlotEdit gesture, int index) {
        if (gesture.release(System.nanoTime() / 1_000_000) && enabled() && index >= 0) {
            rules().toggleLock(index);
            save();
        }
    }

    public static void editClick(int slot, boolean unlink) {
        var current = rules();
        var previous = (Properties) data.clone();
        edit.click(slot, unlink, current);
        if (!previous.equals(data)) save();
    }

    public static SlotRules rules() {
        if (rules == null) {
            var client = Minecraft.getInstance();
            path = FabricLoader.getInstance().getConfigDir()
                    .resolve("vellum-slots-" + client.getUser().getProfileId() + ".properties");
            data = new Properties();
            if (Files.exists(path)) {
                try (var reader = Files.newBufferedReader(path)) {
                    data.load(reader);
                } catch (IOException | IllegalArgumentException failed) {
                    LOGGER.warn("Could not load slot settings from {}", path, failed);
                    data.clear();
                }
            }
            rules = new SlotRules(data);
        }
        return rules;
    }

    public static int index(Player player, Slot slot) {
        return player != null && slot != null && slot.container == player.getInventory() ? slot.getContainerSlot() : -1;
    }

    public static boolean locked(int slot) {
        return slot >= 0 && enabled() && rules().locked(slot);
    }

    public static boolean blocksInput(Player player, int slotId, int button, ContainerInput input) {
        return enabled() && blocksInput(player, slotId, button, input, rules()::locked);
    }

    static boolean blocksInput(Player player, int slotId, int button, ContainerInput input, IntPredicate locked) {
        var menu = player.containerMenu;
        Slot slot = slotId >= 0 && slotId < menu.slots.size() ? menu.getSlot(slotId) : null;
        if (isLocked(player, slot, locked) || input == ContainerInput.SWAP && locked.test(button)) return true;
        if (input == ContainerInput.PICKUP_ALL && !menu.getCarried().isEmpty()) {
            return menu.slots.stream().anyMatch(target -> isLocked(player, target, locked)
                    && ItemStack.isSameItemSameComponents(menu.getCarried(), target.getItem()));
        }
        if (input == ContainerInput.QUICK_MOVE && slot != null && slot.hasItem()) {
            if (index(player, slot) >= 0 && (menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu
                    || menu instanceof HopperMenu || menu instanceof DispenserMenu)) return false;
            // The server computes quick-move destinations. Suppress the click if one could be locked.
            return menu.slots.stream().anyMatch(target -> target != slot && isLocked(player, target, locked)
                    && (target.hasItem()
                    ? ItemStack.isSameItemSameComponents(slot.getItem(), target.getItem())
                            && target.getItem().getCount() < target.getMaxStackSize(slot.getItem())
                    : target.mayPlace(slot.getItem())));
        }
        return false;
    }

    private static boolean isLocked(Player player, Slot slot, IntPredicate locked) {
        int index = index(player, slot);
        return index >= 0 && locked.test(index);
    }

    private static void save() {
        try {
            Files.createDirectories(path.getParent());
            Path temp = Files.createTempFile(path.getParent(), "vellum-slots-", ".tmp");
            try {
                try (var writer = Files.newBufferedWriter(temp)) {
                    data.store(writer, "Vellum slot settings");
                }
                try {
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException failed) {
            LOGGER.warn("Could not save slot settings to {}", path, failed);
        }
    }
}
