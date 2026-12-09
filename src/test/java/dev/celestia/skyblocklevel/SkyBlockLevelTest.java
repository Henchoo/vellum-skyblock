package dev.celestia.skyblocklevel;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkyBlockLevelTest {
    @Test
    void formatsTheLocalPlayersReplyToAnotherPartyMember() {
        assertTrue(SkyBlockLevel.requested("Party > Friend: !level"));
        assertTrue(SkyBlockLevel.requested("§9Party > §b[MVP+] Miner: !level"));
        var tab = List.of("Players (24)", "[571] [MVP+] Miner", " §aSB Level: §8[§4571§8] §b12%", "Bank: 100");
        var level = tab.stream().flatMap(line -> SkyBlockLevel.fromTabLine(line).stream()).findFirst().orElseThrow();
        assertEquals("[Celestia] Skyblock Level: 571 (12/100)", level.partyReply());
        assertEquals("[Celestia] Skyblock Level: 572 (0/100)",
                SkyBlockLevel.fromTabLine("SB Level: [572] 0/100 XP").orElseThrow().partyReply());
        assertEquals(new SkyBlockLevel(571, 12),
                SkyBlockLevel.fromTabLine("SB Level: [571] 12/100 ✦").orElseThrow());
    }

    @Test
    void ignoresOtherChannelsAndUnavailableProgress() {
        assertFalse(SkyBlockLevel.requested("Guild > Miner: !level"));
        assertFalse(SkyBlockLevel.requested("Party > Miner: !level now"));
        assertFalse(SkyBlockLevel.requested("Party > Miner: [Celestia] Skyblock Level: 571 (12/100)"));
        assertTrue(SkyBlockLevel.fromTabLine("[571] [MVP+] Miner").isEmpty());
        assertTrue(SkyBlockLevel.fromTabLine("SB Level: [571]").isEmpty());
        assertTrue(SkyBlockLevel.fromTabLine("SB Level: [571] 100%").isEmpty());
    }
}
