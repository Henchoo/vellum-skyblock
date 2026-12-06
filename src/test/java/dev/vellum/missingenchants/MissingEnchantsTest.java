package dev.vellum.missingenchants;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MissingEnchantsTest {
    @Test
    void readsRealCatalogAndShowsMissingAndBelowMaxEnchants() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/vellum/missingenchants/enchants.json");
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var enchants = new MissingEnchants(reader);
            String sword = enchants.itemType(List.of("Aspect of the End", "LEGENDARY DUNGEON SWORD ✪"));
            assertEquals("SWORD", sword);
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

            assertEquals("FISHING_ROD", enchants.itemType(List.of("Rod", "EPIC FISHING ROD")));
            assertEquals("", enchants.itemType(List.of("Accessory", "RARE ACCESSORY")));
            var oneForAll = enchants.inspect(sword, Map.of("ultimate_one_for_all", 1));
            assertTrue(oneForAll.missing().isEmpty());
        }
    }
}
