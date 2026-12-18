package dev.vellum.dungeonextras.dungeons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class DungeonRngMeterTest {
    @Test
    void readsTheItemAndMasterFloorFromTheServerNotice() {
        assertEquals(new DungeonRngMeter("Dark Claymore", "M7"), DungeonRngMeter.parse(
                "§d§lRNG METER! §r§aReselected the §6Dark Claymore §afor §cCatacombs - Floor 7 (Master Mode)§a!"
                        + " §e§lCLICK HERE §r§ato select a new drop!"));
    }

    @Test
    void readsNormalFloorWithoutChatClickPrompt() {
        assertEquals(new DungeonRngMeter("Necron's Handle", "F7"), DungeonRngMeter.parse(
                "RNG METER! Reselected the Necron's Handle for Catacombs - Floor 7!"));
    }

    @Test
    void ignoresProgressDropBroadcastsAndPlayerChat() {
        assertNull(DungeonRngMeter.parse("RNG Meter - 1,000,600 Stored XP"));
        assertNull(DungeonRngMeter.parse("RNG DROP! A player just found a Dark Claymore!"));
        assertNull(DungeonRngMeter.parse("You set your Catacombs (F7) RNG Meter to drop Wither Catalyst!"));
        assertNull(DungeonRngMeter.parse("Party > Player: RNG METER! Reselected the Dark Claymore for Catacombs - Floor 7!"));
        assertNull(DungeonRngMeter.parse("RNG METER! Reselected the Warden Heart for Revenant Horror!"));
    }
}
