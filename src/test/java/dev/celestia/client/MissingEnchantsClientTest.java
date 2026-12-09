package dev.celestia.client;

import dev.celestia.missingenchants.MissingEnchants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MissingEnchantsClientTest {
    @Test
    void eachHintCanAppearOnItsOwnBeforeRarity() {
        var result = new MissingEnchants.Result(List.of("Fire Aspect"), List.of("Sharpness V → VII"));
        for (boolean missing : new boolean[] {true, false}) {
            var rarity = Component.literal("MYTHIC DUNGEON SWORD");
            var price = Component.literal("Lowest BIN Price");
            var lines = new ArrayList<Component>(List.of(Component.literal("Hyperion"),
                    Component.literal("Fabled Bonus"), Component.empty(), rarity, price));
            MissingEnchantsClient.insertHints(lines, 3, result, missing, !missing);
            assertEquals(List.of(Component.literal("Hyperion"), Component.literal("Fabled Bonus"),
                    Component.empty(), lines.get(3), lines.get(4), Component.empty(), rarity, price), lines);
            assertEquals(missing ? "tooltip.celestia.enchants.missing" : "tooltip.celestia.enchants.upgrades",
                    lines.get(3).getString());
            assertEquals(missing ? "Fire Aspect" : "Sharpness V → VII", lines.get(4).getString());
        }
    }
}
