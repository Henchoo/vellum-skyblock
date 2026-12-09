package dev.celestia.missingenchants;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MissingEnchantsTest {
    @Test
    void readsRealCatalogAndShowsMissingAndBelowMaxEnchants() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/celestia/missingenchants/enchants.json");
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var enchants = new MissingEnchants(reader);
            var footer = enchants.itemType(List.of("Hyperion", "Fabled Bonus", "",
                    "♫ MYTHIC DUNGEON SWORD ♫", "Champion Combat XP: 462.4M", "Lowest BIN Price:"));
            assertEquals(new MissingEnchants.ItemType("SWORD", 3), footer);
            String sword = footer.name();
            var result = enchants.inspect(sword, Map.of("sharpness", 5, "execute", 5));
            assertTrue(result.missing().contains("Ultimate enchant"));
            assertTrue(result.missing().contains("Fire Aspect"));
            assertFalse(result.missing().contains("Prosecute"));
            assertTrue(result.upgrades().contains("Sharpness V → VII"));
            assertEquals(List.of("Soul Eater III → V"),
                    enchants.inspect(sword, Map.of("ultimate_soul_eater", 3)).upgrades());
            assertEquals(List.of("Ultimate Wise III → V"),
                    enchants.inspect(sword, Map.of("ultimate_wise", 3)).upgrades());
            assertEquals(List.of("Duplex III → V"),
                    enchants.inspect("BOW", Map.of("ultimate_reiterate", 3)).upgrades());
            assertEquals(List.of("The One IV → V"),
                    enchants.inspect("NECKLACE", Map.of("ultimate_the_one", 4)).upgrades());

            assertEquals(new MissingEnchants.ItemType("FISHING_ROD", 1),
                    enchants.itemType(List.of("Rod", "EPIC FISHING ROD")));
            assertNull(enchants.itemType(List.of("Accessory", "RARE ACCESSORY")));
            var oneForAll = enchants.inspect(sword, Map.of("ultimate_one_for_all", 1));
            assertTrue(oneForAll.missing().isEmpty());
        }
    }
}
