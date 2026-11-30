package dev.skyblockcompanion.client;

import dev.skyblockcompanion.skyblockitems.SkyBlockCatalog;
import dev.skyblockcompanion.skyblockitems.SkyBlockItemIcons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Locale;

public final class SkyBlockCraftingGuide {
    private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private static final int WRONG_ITEM = 0x99AA2020;
    private static final int MISSING_ITEMS = 0x887C5A16;
    private static Guide active;

    private SkyBlockCraftingGuide() {}

    public static boolean isCraftingGrid(ContainerScreen screen) {
        var server = Minecraft.getInstance().getCurrentServer();
        if (server == null || screen.getMenu().getRowCount() != 6
                || !screen.getTitle().getString().equals("Craft Item")) {
            return false;
        }
        String host = ServerAddress.parseString(server.ip).getHost().toLowerCase(Locale.ROOT);
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }

    public static void show(ContainerScreen screen, SkyBlockCatalog catalog, List<SkyBlockCatalog.Ingredient> inputs) {
        active = new Guide(new WeakReference<>(screen), catalog, inputs);
    }

    public static void draw(ContainerScreen screen, GuiGraphicsExtractor graphics) {
        Guide guide = active;
        if (guide == null || guide.screen().get() != screen) {
            return;
        }
        var font = Minecraft.getInstance().font;
        for (int index = 0; index < GRID.length; index++) {
            var slot = screen.getMenu().getSlot(GRID[index]);
            var expected = guide.inputs().get(index);
            ItemStack actual = slot.getItem();
            int x = slot.x;
            int y = slot.y;
            if (expected.count() == 0) {
                if (!actual.isEmpty()) {
                    graphics.fill(x, y, x + 16, y + 16, WRONG_ITEM);
                }
                continue;
            }
            boolean match = !actual.isEmpty() && itemId(actual).equals(expected.id());
            if (match && actual.getCount() >= expected.count()) {
                continue;
            }
            graphics.fill(x, y, x + 16, y + 16, actual.isEmpty() || match ? MISSING_ITEMS : WRONG_ITEM);
            if (actual.isEmpty()) {
                graphics.fakeItem(SkyBlockItemIcons.icon(guide.catalog(), expected), x, y);
            }
            String count = Integer.toString(expected.count());
            graphics.text(font, count, x + 16 - font.width(count), y + 8, 0xFFFFE390);
        }
    }

    private static String itemId(ItemStack stack) {
        return SkyBlockItemIcons.customItemId(stack)
                .orElseGet(() -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toUpperCase(Locale.ROOT));
    }

    private record Guide(WeakReference<ContainerScreen> screen, SkyBlockCatalog catalog,
                         List<SkyBlockCatalog.Ingredient> inputs) {}
}
