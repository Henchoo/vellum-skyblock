package dev.skyblockcompanion.skyblockitems;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.component.ItemLore;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkyBlockItemIconsTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup())
                .forEach(DataComponentInitializers.PendingComponents::apply);
    }

    @Test
    void prefersFullCatalogLoreOverMuseumOverlayLore() {
        assertEquals(List.of("Damage: +260", "Intelligence: +350", "", "LEGENDARY DUNGEON SWORD"),
                iconLore("HYPERION", List.of("§7Damage: §c+260", "§7Intelligence: §b+350", "",
                        "§6§lLEGENDARY DUNGEON SWORD")));
    }

    @Test
    void keepsOverlayLoreWhenCatalogHasNone() {
        assertEquals(List.of("Museum: Donated"), iconLore("OVERLAY_ONLY", List.of()));
    }

    private static List<String> iconLore(String id, List<String> lore) {
        var item = new SkyBlockCatalog.Item(id, "minecraft:iron_sword", 0, id, lore, "");
        var overlay = """
                {id:"minecraft:iron_sword",count:1,components:{
                    "!minecraft:item_model":{},"minecraft:lore":[{text:"Museum: Donated"}]
                }}
                """;
        var catalog = new SkyBlockCatalog(Map.of(id, item), Map.of(), List.of(), Map.of(id, overlay));
        var icon = SkyBlockItemIcons.icon(catalog, new SkyBlockCatalog.Ingredient(id, 1));
        return icon.getOrDefault(DataComponents.LORE, ItemLore.EMPTY)
                .lines().stream().map(Component::getString).toList();
    }
}
