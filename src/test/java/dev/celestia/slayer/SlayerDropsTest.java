package dev.celestia.slayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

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
        assertEquals("[Celestia] Judgement Core: 0", drops.partyReply("Party > [MVP+] Player: !judge"));
        drops.observeChat("SLAYER BOSS! The ☠ Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("§6§lCRAZY RARE DROP! §r(Judgement Core) (+133% ✯ Magic Find)", 3));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Celestia] Judgement Core: 1", reloaded.partyReply("Party > Player: !Judgement Core"));
        assertNull(reloaded.partyReply("Guild > Player: !judge"));
        assertNull(reloaded.partyReply("Party > Player: [Celestia] Judgement Core: 1"));
    }

    @Test
    void ignoresSboCommandsAndSinceAliasesFromTheHelpList() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        for (String command : ("help chim chimls stick relic dye feathers profit playtime mobs burrows mf stats "
                + "since inq king manti core corels wool woolls").split(" ")) {
            assertNull(drops.partyReply("Party > Player: !" + command), command);
        }
    }

    @Test
    void resolvesShortAliasesWithoutGuessingAmbiguousDrops() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("CRAZY RARE DROP! (Warden Heart)", 3));
        assertEquals("[Celestia] Warden Heart: 1", drops.partyReply("Party > Player: !heart"));
        assertEquals("[Celestia] Warden Heart: 1", drops.partyReply("Party > Player: !WARDEN"));
        assertEquals("[Celestia] Warden Heart: 1", drops.partyReply("Party > Player: !wh"));
        assertEquals("[Celestia] Plasma Nucleus: 0", drops.partyReply("Party > Player: !plasma"));
        assertEquals("[Celestia] Judgement Core: 0", drops.partyReply("Party > Player: !judge"));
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
        assertEquals("[Celestia] Fine Opal Gemstone: 2", drops.partyReply("Party > Player: !fineopalgemstone"));
        assertEquals("[Celestia] Duplex I: 1", drops.partyReply("Party > Player: !duplex"));
        assertEquals("[Celestia] Enchanted Blaze Powder: 1",
                drops.partyReply("Party > Player: !enchantedblazepowder"));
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
        assertEquals("[Celestia] Summoning Eye: 1", drops.partyReply("Party > Player: !summoningeye"));
    }

    @Test
    void countsCommonInventoryLootAndDelayedSacksAcrossSlayerKills() throws Exception {
        var file = directory.resolve("all-drops.properties");
        var drops = new SlayerDrops(file);
        String spawn = "SLAYER BOSS! The Revenant Horror V spawned!";
        String completion = "SLAYER QUEST COMPLETE!";
        drops.observeChat(spawn, 100);
        assertFalse(drops.observeInventory(Map.of("Revenant Flesh", 100), 150, true));
        assertFalse(drops.observeInventory(Map.of("Revenant Flesh", 110), 200, true));
        assertFalse(drops.observeInventory(Map.of("Revenant Flesh", 170), 2_000, true));
        assertTrue(drops.observeChat(completion, 2_001));
        assertTrue(drops.observeInventory(Map.of("Revenant Flesh", 170, "Foul Flesh", 4), 2_002, true));
        assertFalse(drops.observeInventory(Map.of("Revenant Flesh", 170, "Foul Flesh", 4), 2_003, true));
        assertFalse(drops.observeChat("RARE DROP! (Foul Flesh)", 2_004));

        drops.observeChat("SLAYER BOSS! The Sven Packmaster IV spawned!", 3_000);
        assertTrue(drops.observeSackAdditions("Added items:\n+1,200 Revenant Flesh (Slayer Sack)\n+99 Wolf Tooth",
                30_000));
        assertFalse(drops.observeSackAdditions("Added items:\n+100 Revenant Flesh", 62_002));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Celestia] Revenant Flesh: 1260", reloaded.partyReply("Party > Player: !revflesh"));
        assertEquals("[Celestia] Foul Flesh: 4", reloaded.partyReply("Party > Player: !foulflesh"));
        assertEquals("[Celestia] Wolf Tooth: 0", reloaded.partyReply("Party > Player: !wolftooth"));
    }

    @Test
    void inventoryRebaselineAndWorldResetDiscardUnattributedLoot() {
        var drops = new SlayerDrops(directory.resolve("all-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Riftstalker Bloodfiend V spawned!", 1);
        assertFalse(drops.observeInventory(Map.of("Coven Seal", 100), 2, true));
        drops.forgetInventory();
        assertFalse(drops.observeInventory(Map.of("Coven Seal", 200), 3, false));
        assertFalse(drops.observeChat("SLAYER QUEST COMPLETE!", 4));
        assertTrue(drops.observeInventory(Map.of("Coven Seal", 250), 5, true));
        drops.resetQuest();
        assertFalse(drops.observeSackAdditions("Added items:\n+100 Coven Seal", 6));
        assertEquals("[Celestia] Coven Seal: 50", drops.partyReply("Party > Player: !covenseal"));
    }

    @Test
    void movingCreditedLootIntoSacksDoesNotCountItAgainInEitherPacketOrder() {
        var drops = new SlayerDrops(directory.resolve("all-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 1);
        drops.observeInventory(Map.of("Revenant Flesh", 100), 2, true);
        drops.observeChat("SLAYER QUEST COMPLETE!", 3);
        assertTrue(drops.observeInventory(Map.of("Revenant Flesh", 160), 4, true));

        assertFalse(drops.observeInventory(Map.of("Revenant Flesh", 30), 10_000, false));
        assertFalse(drops.observeSackAdditions("Added items:\n+130 Revenant Flesh", 10_010));

        assertTrue(drops.observeSackAdditions("Added items:\n+35 Revenant Flesh", 20_000));
        assertTrue(drops.observeInventory(Map.of(), 20_001, false));
        assertEquals("[Celestia] Revenant Flesh: 65", drops.partyReply("Party > Player: !revflesh"));
    }

    @Test
    void countsPointyEyeAnnouncedBeforeCocoonedQuestCompletes() {
        var drops = new SlayerDrops(directory.resolve("all-drops.properties"));
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1_000);
        drops.observeInventory(Map.of("Wolf Tooth", 10), 2_000, true);
        assertFalse(drops.observeChat("CRAZY RARE DROP! (◆ Spirit Rune I)", 20_000));
        drops.observeChat("  YOU COCOONED YOUR SLAYER BOSS", 30_000);
        assertFalse(drops.observeChat("CRAZY RARE DROP! (Pointy Eye) (+121\uE01A Magic Find)", 31_000));
        assertFalse(drops.observeInventory(Map.of("Wolf Tooth", 11), 32_000, true));
        assertEquals("[Celestia] Pointy Eye: 0", drops.partyReply("Party > Player: !pointy"));
        assertTrue(drops.observeChat("  SLAYER QUEST COMPLETE!", 36_000));
        assertFalse(drops.observeChat("  SLAYER QUEST COMPLETE!", 36_100));
        assertEquals("[Celestia] Pointy Eye: 1", drops.partyReply("Party > Player: !pointy"));
        assertEquals("[Celestia] Spirit Rune: 0", drops.partyReply("Party > Player: !spiritrune"));
        assertEquals("[Celestia] Wolf Tooth: 0", drops.partyReply("Party > Player: !wolftooth"));
    }

    @Test
    void countsAnnouncedRunesWithTheirDisplayedLevel() {
        var drops = new SlayerDrops(directory.resolve("all-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("CRAZY RARE DROP! (◆ Enchant Rune I) (+156% ✯ Magic Find)", 3));
        assertEquals("[Celestia] Enchant Rune: 1", drops.partyReply("Party > Player: !enchantrune"));
    }
}
