package dev.skyblockcompanion.skyblockitems;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyBlockCatalogTest {
    @Test
    void preservesCraftingSlotsForgeAmountsAndCompatibleItemOverlays() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "repo/constants/parents.json", """
                    {"COBBLESTONE_GENERATOR_1": ["COBBLESTONE_GENERATOR_2"]}
                    """);
            write(zip, "repo/items/COBBLESTONE_GENERATOR_1.json", """
                    {"internalname": "COBBLESTONE_GENERATOR_1", "displayname": "Cobblestone Minion I"}
                    """);
            write(zip, "repo/items/COBBLESTONE_GENERATOR_2.json", """
                    {"internalname": "COBBLESTONE_GENERATOR_2", "recipe": {
                        "A1": "COBBLESTONE:20", "B2": "COBBLESTONE_GENERATOR_1:1", "C3": "COBBLESTONE:20"
                    }}
                    """);
            write(zip, "repo/items/REFINED_MITHRIL.json", """
                    {"internalname": "REFINED_MITHRIL", "crafttext": "Requires: HotM 2", "recipes": [
                        {"type": "forge", "inputs": ["ENCHANTED_MITHRIL:160"], "count": 1, "duration": 21600},
                        {"type": "crafting", "A2": "MITHRIL:64", "count": 2}
                    ]}
                    """);
            write(zip, "repo/itemsOverlay/4790/REFINED_MITHRIL.snbt", "{id:\"minecraft:paper\"}");
            write(zip, "repo/itemsOverlay/5000/REFINED_MITHRIL.snbt", "{id:\"minecraft:stone\"}");
            write(zip, "repo/itemsOverlay/4903/REFINED_MITHRIL.snbt", "{id:\"minecraft:iron_ingot\"}");
        }

        var catalog = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 4903);
        assertEquals(3, catalog.items().size());
        assertTrue(catalog.families().get("COBBLESTONE_GENERATOR_1").contains("COBBLESTONE_GENERATOR_2"));
        assertEquals("{id:\"minecraft:iron_ingot\"}", catalog.itemOverlays().get("REFINED_MITHRIL"));

        var crafting = catalog.recipes().getFirst();
        assertEquals(9, crafting.ingredients().size());
        assertEquals(SkyBlockCatalog.Ingredient.EMPTY, crafting.ingredients().get(1));
        assertEquals(new SkyBlockCatalog.Ingredient("COBBLESTONE_GENERATOR_1", 1), crafting.ingredients().get(4));

        var forge = catalog.recipes().stream().filter(SkyBlockCatalog.Recipe::forge).findFirst().orElseThrow();
        assertEquals(new SkyBlockCatalog.Ingredient("ENCHANTED_MITHRIL", 160), forge.ingredients().getFirst());
        assertEquals(21600, forge.durationSeconds());
        assertEquals("Requires: HotM 2", forge.requirement());
        assertEquals(2, catalog.recipes().getLast().output().count());
    }

    @Test
    void indexesShopPurchasesAndMobDropsByTheItemObtained() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "constants/parents.json", "{\"WHEAT\":[]}");
            write(zip, "items/FARM_MERCHANT_NPC.json", """
                    {"internalname":"FARM_MERCHANT_NPC","recipes":[
                        {"type":"npc_shop","cost":["SKYBLOCK_COPPER:500.0"],"result":"WHEAT:3.0"}]}
                    """);
            write(zip, "items/GRAVEYARD_ZOMBIE_MONSTER.json", """
                    {"internalname":"GRAVEYARD_ZOMBIE_MONSTER","recipes":[
                        {"type":"drops","drops":[{"id":"POISONOUS_POTATO","chance":"5%"}]}]}
                    """);
        }
        var recipes = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).recipes();
        var shop = recipes.getFirst();
        assertEquals(SkyBlockCatalog.Kind.SHOP, shop.kind());
        assertEquals(new SkyBlockCatalog.Ingredient("WHEAT", 3), shop.output());
        assertEquals(new SkyBlockCatalog.Ingredient("SKYBLOCK_COPPER", 500), shop.ingredients().get(1));
        var drop = recipes.getLast();
        assertEquals(SkyBlockCatalog.Kind.DROP, drop.kind());
        assertEquals("GRAVEYARD_ZOMBIE_MONSTER", drop.ingredients().getFirst().id());
        assertEquals("POISONOUS_POTATO", drop.output().id());
        assertEquals("Drop chance: 5%", drop.requirement());
    }

    private static void write(ZipOutputStream zip, String name, String contents) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(contents.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
