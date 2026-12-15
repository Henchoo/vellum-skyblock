package dev.vellum.skyblockitems;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyBlockCatalogTest {
    @Test
    void enchantmentBooksShowOnlySourcesForTheirTier() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "constants/parents.json", "{\"GIANT_KILLER;5\":[]}");
            for (int level : List.of(5, 6, 7, 8)) {
                write(zip, "items/GIANT_KILLER;" + level + ".json", """
                        {"internalname":"GIANT_KILLER;%d","itemid":"minecraft:enchanted_book",
                        "lore":["","§6Sources:"," §7- Enchantment Table (§aI-V§7)",
                        " §7- Dark Auction (§aVI§7)"," §7- Experiments (§aVI-VII§7)",
                        " §7- Catacombs (§aVII§7)","","§6Applied To:"," §7- §fSword"],
                        "recipe":{"A1":"PAPER"}}
                        """.formatted(level));
            }
        }
        var items = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).items();
        assertEquals(List.of("", "§6Sources:", " §7- Enchantment Table (§aI-V§7)", "",
                "§6Applied To:", " §7- §fSword"), items.get("GIANT_KILLER;5").lore());
        assertEquals(List.of("", "§6Sources:", " §7- Dark Auction (§aVI§7)", " §7- Experiments (§aVI-VII§7)",
                "", "§6Applied To:", " §7- §fSword"), items.get("GIANT_KILLER;6").lore());
        assertEquals(List.of("", "§6Sources:", " §7- Experiments (§aVI-VII§7)", " §7- Catacombs (§aVII§7)",
                "", "§6Applied To:", " §7- §fSword"), items.get("GIANT_KILLER;7").lore());
        assertEquals(List.of("", "§6Applied To:", " §7- §fSword"), items.get("GIANT_KILLER;8").lore());
    }

    @Test
    void loadsKatUpgradesWithRaritySpecificPetsAndOptionalCosts() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "constants/parents.json", "{\"BLUE_WHALE;3\":[\"BLUE_WHALE;4\"]}");
            write(zip, "items/BLUE_WHALE;4.json", """
                    {"internalname":"BLUE_WHALE;4","recipes":[
                        {"type":"katgrade","coins":9000000,"time":1036800,"input":"BLUE_WHALE;3",
                         "output":"BLUE_WHALE;4","items":["ENCHANTED_COOKED_FISH:8"]},
                        {"type":"katgrade","coins":0,"time":0,"input":"BLUE_WHALE;2",
                         "output":"BLUE_WHALE;3","items":[]},
                        {"type":"katgrade","coins":1,"time":1,"input":"","output":"BLUE_WHALE;4","items":[]}
                    ]}
                    """);
        }

        var recipes = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).recipes();
        assertEquals(2, recipes.size());
        var legendary = recipes.getFirst();
        assertEquals(SkyBlockCatalog.Kind.KAT, legendary.kind());
        assertEquals(new SkyBlockCatalog.Ingredient("BLUE_WHALE;4", 1), legendary.output());
        assertEquals(1036800, legendary.durationSeconds());
        assertEquals(List.of(new SkyBlockCatalog.Ingredient("BLUE_WHALE;3", 1),
                new SkyBlockCatalog.Ingredient("ENCHANTED_COOKED_FISH", 8),
                new SkyBlockCatalog.Ingredient("SKYBLOCK_COIN", 9000000)), legendary.ingredients());
        assertEquals(List.of(new SkyBlockCatalog.Ingredient("BLUE_WHALE;2", 1)), recipes.getLast().ingredients());
    }

    @Test
    void matchesHeldPetsToTheCorrectCatalogRarity() {
        assertEquals("BLUE_WHALE;3", SkyBlockCatalog.petItemId("""
                {"type":"BLUE_WHALE","tier":"EPIC","exp":1234}
                """).orElseThrow());
        assertTrue(SkyBlockCatalog.petItemId("{\"type\":\"BLUE_WHALE\",\"tier\":\"UNKNOWN\"}").isEmpty());
        assertTrue(SkyBlockCatalog.petItemId("{").isEmpty());
    }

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
                        {"type":"drops","render":"Zombie","drops":[{"id":"POISONOUS_POTATO","chance":"5%"}]},
                        {"type":"drops","render":"@neurepo:mobs/crypt_ghoul.json","drops":["ROTTEN_FLESH"]},
                        {"type":"drops","render":"@neurepo:mobs/missing.json","drops":["UNKNOWN_DROP"]}]}
                    """);
            write(zip, "repo/mobs/crypt_ghoul.json", """
                    {"entity":"Zombie","entitytype":"minecraft:zombie","modifiers":[{"type":"equipment"}]}
                    """);
        }
        var recipes = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).recipes();
        var shop = recipes.getFirst();
        assertEquals(SkyBlockCatalog.Kind.SHOP, shop.kind());
        assertEquals(new SkyBlockCatalog.Ingredient("WHEAT", 3), shop.output());
        assertEquals(new SkyBlockCatalog.Ingredient("SKYBLOCK_COPPER", 500), shop.ingredients().get(1));
        var drop = recipes.get(1);
        assertEquals(SkyBlockCatalog.Kind.DROP, drop.kind());
        assertEquals("GRAVEYARD_ZOMBIE_MONSTER", drop.ingredients().getFirst().id());
        assertEquals("POISONOUS_POTATO", drop.output().id());
        assertEquals("Drop chance: 5%", drop.mobDrops().getFirst().details());
        assertEquals("zombie", drop.mobModel());
        assertEquals("minecraft:zombie", recipes.get(2).mobModel());
        assertEquals("", recipes.getLast().mobModel());
    }

    @Test
    void keepsAllDropsAndTheirDetailsTogetherForEachSphinxForm() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "constants/parents.json", "{\"BRAIN_FOOD\":[]}");
            write(zip, "items/SPHINX_MONSTER.json", """
                    {"internalname":"SPHINX_MONSTER","displayname":"Sphinx","recipes":[
                        {"type":"drops","name":"§2Exalted Sphinx","render":"@neurepo:mobs/sphinx.json","drops":[
                            {"id":"ANCIENT_CLAW:16","chance":"100%"},
                            {"id":"BRAIN_FOOD","chance":"0.5%"},
                            {"id":"SHARD","extra":["Catch with a Pocket Black Hole"]}]},
                        {"type":"drops","name":"§2Empyrean Sphinx","render":"@neurepo:mobs/sphinx.json","drops":[
                            {"id":"ANCIENT_CLAW:32","chance":"100%"},
                            {"id":"BRAIN_FOOD","chance":"1%"},"EXAMPLE_DROP"]}
                    ]}
                    """);
            write(zip, "mobs/sphinx.json", "{\"entitytype\":\"minecraft:zombie\"}");
        }

        var tables = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).recipes();
        assertEquals(List.of("§2Exalted Sphinx", "§2Empyrean Sphinx"),
                tables.stream().map(SkyBlockCatalog.Recipe::mobName).toList());
        assertEquals(List.of("minecraft:zombie", "minecraft:zombie"),
                tables.stream().map(SkyBlockCatalog.Recipe::mobModel).toList());
        assertEquals(List.of(
                new SkyBlockCatalog.MobDrop(new SkyBlockCatalog.Ingredient("ANCIENT_CLAW", 16), "Drop chance: 100%"),
                new SkyBlockCatalog.MobDrop(new SkyBlockCatalog.Ingredient("BRAIN_FOOD", 1), "Drop chance: 0.5%"),
                new SkyBlockCatalog.MobDrop(new SkyBlockCatalog.Ingredient("SHARD", 1), "Catch with a Pocket Black Hole")
        ), tables.getFirst().mobDrops());
        assertEquals(List.of(
                new SkyBlockCatalog.MobDrop(new SkyBlockCatalog.Ingredient("ANCIENT_CLAW", 32), "Drop chance: 100%"),
                new SkyBlockCatalog.MobDrop(new SkyBlockCatalog.Ingredient("BRAIN_FOOD", 1), "Drop chance: 1%"),
                new SkyBlockCatalog.MobDrop(new SkyBlockCatalog.Ingredient("EXAMPLE_DROP", 1), "")
        ), tables.getLast().mobDrops());
    }

    @Test
    void keepsSameNamedMobTablesSeparateByLevelEvenWithIdenticalLoot() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "constants/parents.json", "{\"STRING\":[]}");
            write(zip, "items/ARACHNE_BOSS.json", """
                    {"internalname":"ARACHNE_BOSS","recipes":[
                        {"type":"drops","name":"Arachne","level":87,"drops":["STRING"]},
                        {"type":"drops","name":"Arachne","level":143,"drops":["STRING"]}
                    ]}
                    """);
        }

        var tables = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).recipes();
        assertEquals(List.of(87, 143), tables.stream().map(SkyBlockCatalog.Recipe::mobLevel).toList());
    }

    @Test
    void resolvesMythicBeeStatsAndAbilitiesAfterReadingTheWholeArchive() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            write(zip, "repo/items/BEE;5.json", """
                    {"internalname":"BEE;5","displayname":"[Lvl {LVL}] Bee",
                     "lore":["§c+{STRENGTH}", "+{0} Intelligence", "{4}% chance", "+{5} Fortune"],
                     "recipe":{"A1":"HONEY:1"}}
                    """);
            write(zip, "repo/constants/parents.json", "{\"BEE;5\":[]}");
            write(zip, "repo/constants/petnums.json", """
                    {"BEE":{"MYTHIC":{
                      "1":{"statNums":{"STRENGTH":5.25},"otherNums":[1.09,1.07,1.04,0.4,0.0002,1.6]},
                      "100":{"statNums":{"STRENGTH":30.0},"otherNums":[10,8,5,40,0.02,160]}}}}
                    """);
        }
        var bee = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).items().get("BEE;5");
        assertEquals("[Lvl 1 → 100] Bee", bee.name());
        assertEquals(java.util.List.of("§c+5.25 → 30", "+1.09 → 10 Intelligence",
                "0.0002 → 0.02% chance", "+1.6 → 160 Fortune"), bee.lore());
    }

    @Test
    void resolvesSpecialAndVerySpecialPhoenixPreviews() throws IOException {
        var archive = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(archive)) {
            for (int tier : List.of(7, 8)) {
                write(zip, "items/PHOENIX;" + tier + ".json", """
                        {"internalname":"PHOENIX;%d","displayname":"[Lvl {LVL}] Phoenix",
                         "lore":["§c+{STRENGTH}","§b+{INTELLIGENCE}","{0} for {1}s","{2}x for {3}s"],
                         "recipe":{"A1":"FEATHER"}}
                        """.formatted(tier));
            }
            write(zip, "constants/parents.json", "{\"PHOENIX;8\":[\"PHOENIX;7\"]}");
            String numbers = """
                    {"1":{"statNums":{"STRENGTH":10.5,"INTELLIGENCE":51},"otherNums":[10.1,2,1.1,2]},
                     "100":{"statNums":{"STRENGTH":60,"INTELLIGENCE":150},"otherNums":[20,4,13,4]}}
                    """;
            write(zip, "constants/petnums.json",
                    "{\"PHOENIX\":{\"SPECIAL\":" + numbers + ",\"VERY_SPECIAL\":" + numbers + "}}");
        }

        var items = SkyBlockCatalog.read(new ByteArrayInputStream(archive.toByteArray()), 0).items();
        for (int tier : List.of(7, 8)) {
            var phoenix = items.get("PHOENIX;" + tier);
            assertEquals("[Lvl 1 → 100] Phoenix", phoenix.name());
            assertEquals(List.of("§c+10.5 → 60", "§b+51 → 150", "10.1 → 20 for 2 → 4s",
                    "1.1 → 13x for 2 → 4s"), phoenix.lore());
        }
        assertEquals("PHOENIX;7", SkyBlockCatalog.petItemId("""
                {"type":"PHOENIX","tier":"SPECIAL"}
                """).orElseThrow());
        assertEquals("PHOENIX;8", SkyBlockCatalog.petItemId("""
                {"type":"PHOENIX","tier":"VERY_SPECIAL"}
                """).orElseThrow());
    }

    private static void write(ZipOutputStream zip, String name, String contents) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(contents.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
