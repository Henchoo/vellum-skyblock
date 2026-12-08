package dev.vellum.slayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlayerDropsTest {
    @TempDir Path directory;

    @Test
    void repliesToPartyRequestsWithSavedCounts() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        var drops = new SlayerDrops(file);
        assertEquals("[Vellum] Judgement Core: 0", drops.partyReply("Party > [MVP+] Player: !core"));
        drops.observeChat("SLAYER BOSS! The ☠ Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("§6§lCRAZY RARE DROP! §r(Judgement Core) (+133% ✯ Magic Find)", 3));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Judgement Core: 1", reloaded.partyReply("Party > Player: !Judgement Core"));
        assertNull(reloaded.partyReply("Guild > Player: !core"));
        assertNull(reloaded.partyReply("Party > Player: [Vellum] Judgement Core: 1"));
    }

    @Test
    void resolvesShortAliasesWithoutGuessingAmbiguousDrops() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("CRAZY RARE DROP! (Warden Heart)", 3));
        assertEquals("[Vellum] Warden Heart: 1", drops.partyReply("Party > Player: !heart"));
        assertEquals("[Vellum] Warden Heart: 1", drops.partyReply("Party > Player: !WARDEN"));
        assertEquals("[Vellum] Warden Heart: 1", drops.partyReply("Party > Player: !wh"));
        assertEquals("[Vellum] Plasma Nucleus: 0", drops.partyReply("Party > Player: !plasma"));
        assertEquals("[Vellum] Judgement Core: 0", drops.partyReply("Party > Player: !judge"));
        assertNull(drops.partyReply("Party > Player: !shard"));
        assertNull(drops.partyReply("Party > Player: !level"));
        assertFalse(drops.observeChat("RARE DROP! (Heart)", 4));
    }

    @Test
    void onlyCountsEligibleItemsNearAnObservedSlayerKill() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        assertFalse(drops.observeChat("RARE DROP! (Summoning Eye)", 0));
        drops.observeChat("SLAYER BOSS! The Inferno Demonlord IV spawned!", 1);
        assertFalse(drops.observeChat("RARE DROP! (Summoning Eye)", 2));
        assertFalse(drops.observeChat("RARE DROP! (Enchanted Blaze Powder)", 3));
        assertFalse(drops.observeChat("RARE DROP! (Enchanted Book (Duplex I))", 4));
        assertTrue(drops.observeChat("SLAYER QUEST COMPLETE!", 5));
        assertTrue(drops.observeChat("RARE DROP! (2x Fine Opal Gemstone)", 6));
        assertFalse(drops.observeChat("RARE DROP! (Fine Opal Gemstone)", 5_006));
        assertEquals("[Vellum] Fine Opal Gemstone: 2", drops.partyReply("Party > Player: !fineopalgemstone"));
        assertEquals("[Vellum] Duplex I: 1", drops.partyReply("Party > Player: !duplex"));
        assertNull(drops.partyReply("Party > Player: !enchantedblazepowder"));
    }

    @Test
    void discardsOtherDropsDuringLongFightsAndFailedQuests() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        assertFalse(drops.observeChat("RARE DROP! (Summoning Eye)", 2));
        assertFalse(drops.observeChat("SLAYER QUEST COMPLETE!", 2_000));
        assertTrue(drops.observeChat("RARE DROP! (Summoning Eye)", 2_001));
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 3_000);
        assertFalse(drops.observeChat("RARE DROP! (Summoning Eye)", 3_001));
        drops.observeChat("SLAYER QUEST FAILED!", 3_002);
        assertEquals("[Vellum] Summoning Eye: 1", drops.partyReply("Party > Player: !summoningeye"));
    }
}
