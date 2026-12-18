package dev.vellum.slayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlayerDropsTest {
    @TempDir Path directory;

    @Test
    void firstManualDropStartsSinceAtLatestBossAndSurvivesReload() throws Exception {
        var file = directory.resolve("drops.properties");
        var drops = new SlayerDrops(file);
        drops.adjustManualBosses("wolf", 100);
        drops.adjustManualDrops("plasma", 1, 0, "");
        String since = "Party > Player: !since plasma";
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 0", drops.partyReply(since));
        var loaded = new SlayerDrops(file);
        loaded.load();
        loaded.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1);
        loaded.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertThrows(SlayerDrops.FirstDropException.class, () -> loaded.adjustManualDrops("plasma", 1, 0, ""));
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 1", loaded.partyReply(since));
        loaded.observeChat("INSANE DROP! (Plasma Nucleus)", 3);
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 0", loaded.partyReply(since));
        assertEquals("[Vellum] Plasma Nucleus: 2 (1.98% - 1/50.5)", loaded.partyReply("Party > Player: !plasma"));
    }

    @Test
    void firstSupportsStacksAndSharedDropsAndCanBeUndone() throws Exception {
        var drops = new SlayerDrops(directory.resolve("drops.properties"));
        drops.adjustManualBosses("wolf", 10);
        drops.adjustManualBosses("zombie", 20);
        drops.adjustManualDrops("hw", 4, 4, "");
        assertEquals("[Vellum] Sven Packmaster since Hamster Wheel: 0", drops.partyReply("Party > Player: !since hw"));
        drops.adjustManualDrops("hw", -1);
        assertEquals("[Vellum] Sven Packmaster since Hamster Wheel: 10", drops.partyReply("Party > Player: !since hw"));
        assertThrows(SlayerDrops.FirstDropException.class, () -> drops.adjustManualDrops("Paragon Shard", 1, 0, ""));
        drops.adjustManualDrops("Paragon Shard", 1, 0, "wolf");
        assertThrows(IllegalStateException.class, () -> drops.adjustManualBosses("wolf", -10));
        assertEquals("[Vellum] Sven Packmaster since Paragon Shard: 0", drops.partyReply("Party > Player: !since Paragon Shard"));
    }

    @Test
    void countsOriginalInsaneDropAndIgnoresPartyCopy() {
        var drops = new SlayerDrops(directory.resolve("drops.properties"));
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        String announcement = "INSANE DROP! (Plasma Nucleus) (+134 Magic Find)";
        assertFalse(drops.observeChat("Party > [MVP++] XxColdMoonxX: " + announcement, 3));
        assertTrue(drops.observeChat(announcement, 4));
        assertEquals("[Vellum] Plasma Nucleus: 1 (100% - 1/1)", drops.partyReply("Party > Player: !plasma"));
    }

    @Test
    void omitsRateWhenOlderItemTotalsCannotBeConvertedToDropEvents() throws Exception {
        var file = directory.resolve("drops.properties");
        Files.writeString(file, "summoningeye=3\nbossKills.enderman=1000\n");
        var drops = new SlayerDrops(file);
        drops.load();
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("RARE DROP! (Summoning Eye)", 3);
        assertEquals("[Vellum] Summoning Eye: 4", drops.partyReply("Party > Player: !summoningeye"));
    }

    @Test
    void usesAllSavedBossKillsAndSingleDropsWithoutARecap() throws Exception {
        var file = directory.resolve("drops.properties");
        Files.writeString(file, """
                bossKills.wolf=100
                rateStart.wolf=80
                plasmanucleus=2
                rateDropKills.wolf.plasmanucleus=1
                """);
        var drops = new SlayerDrops(file);
        drops.load();
        assertEquals("[Vellum] Plasma Nucleus: 2 (2% - 1/50)", drops.partyReply("Party > Player: !plasma"));
    }

    @Test
    void importsEmblemTotalsWithoutCountingManualOrRepeatedKillsTwice() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        Files.writeString(file, """
                bossKills.wolf=24
                rateStart.wolf=8
                rateRecapExtra.wolf=151
                manualBosses.wolf=108
                hamsterwheel=44
                rateHistoricalDrops.hamsterwheel=10
                rateDropKills.wolf.hamsterwheel=1
                manualDrops.hamsterwheel=68
                manualStackSize.hamsterwheel=4
                """);
        var drops = new SlayerDrops(file);
        drops.load();
        var tooltip = List.of("Requires Sven Packmaster V Completion",
                "Sven Packmaster XP: 1,086,530", "§7Total Tier 5 Kills: §5283");
        assertFalse(drops.observeEmblemTooltip(List.of("Total Tier 5 Kills: 999"), Map.of()));
        assertTrue(drops.observeEmblemTooltip(tooltip, Map.of()));
        assertFalse(drops.observeEmblemTooltip(tooltip, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> drops.adjustManualBosses("wolf", 1));
        String since = "Party > Player: !since plasma";
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 283", drops.partyReply(since));
        assertEquals("[Vellum] Hamster Wheel: 112", drops.partyReply("Party > Player: !hw"));

        drops.observeChat("SLAYER BOSS! The Sven Packmaster IV spawned!", 1);
        assertTrue(drops.observeChat("SLAYER QUEST COMPLETE!", 2));
        drops.observeChat("RARE DROP! (3x Hamster Wheel)", 3);
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 284", drops.partyReply(since));
        assertEquals("[Vellum] Hamster Wheel: 115", drops.partyReply("Party > Player: !hw"));
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 4);
        assertTrue(drops.observeChat("SLAYER QUEST COMPLETE!", 5));
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 6);
        assertTrue(drops.observeChat("SLAYER QUEST COMPLETE!", 7));
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 286", drops.partyReply(since));
        assertFalse(drops.observeEmblemTooltip(tooltip, Map.of()));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 286", reloaded.partyReply(since));
        assertTrue(reloaded.observeEmblemTooltip(
                List.of("Sven Packmaster XP: 1,088,030", "Total Tier 5 Kills: 284"), Map.of()));
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 286", reloaded.partyReply(since));
        assertTrue(reloaded.observeEmblemTooltip(
                List.of("Sven Packmaster XP: 1,089,530", "Total Tier 5 Kills: 285"), Map.of()));
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 286", reloaded.partyReply(since));
    }

    @Test
    void keepsOtherTierKillsWhenTheEmblemStartsShowingAHigherTier() throws Exception {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        var recapFile = directory.resolve("wolf-recap.properties");
        Files.writeString(recapFile, "tier-III=5\ntier-IV=10\n");
        var recap = new SlayerRecap(SlayerRecap.Type.WOLF, recapFile);
        recap.load();
        var recaps = Map.of(SlayerRecap.Type.WOLF, recap);
        assertTrue(drops.observeEmblemTooltip(List.of("Sven Packmaster XP: 10,000", "Total Tier 4 Kills: 10"), recaps));
        drops.observeChat("SLAYER BOSS! The Sven Packmaster II spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 3);
        drops.observeChat("SLAYER QUEST COMPLETE!", 4);
        assertTrue(drops.observeEmblemTooltip(List.of("Sven Packmaster XP: 11,750", "Total Tier 5 Kills: 1"), recaps));
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 17",
                drops.partyReply("Party > Player: !since plasma"));
    }

    @Test
    void remembersWhenAnAnnouncedItemDropsInStacks() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        var drops = new SlayerDrops(file);
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("CRAZY RARE DROP! (2x Paragon Shard)", 3);
        drops.save();
        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Paragon Shard: 2", reloaded.partyReply("Party > Player: !paragon"));
    }

    @Test
    void adjustsHistoricalDropsAndBossesWithoutMovingTheActualLastDrop() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        var drops = new SlayerDrops(file);
        String core = "Party > Player: !jc";
        String since = "Party > Player: !since jc";
        assertNull(drops.adjustManualBosses("unknown", 100));
        assertNull(drops.adjustManualDrops("unknown", 1));
        assertThrows(IllegalStateException.class, () -> drops.adjustManualDrops("jc", 1));
        assertEquals("Enderman kills: 100", drops.adjustManualBosses("Voidgloom Seraph", 100).summary());
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 100", drops.partyReply(since));
        assertEquals("[Vellum] Judgement Core: 1 (1% - 1/100)", drops.adjustManualDrops("jc", 1).summary());
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 99", drops.partyReply(since));
        assertEquals("[Vellum] Judgement Core: 2 (2% - 1/50)", drops.adjustManualDrops("jc", 1).summary());
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 98", drops.partyReply(since));
        drops.adjustManualDrops("jc", -1);
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 99", drops.partyReply(since));
        assertThrows(IllegalStateException.class, () -> drops.adjustManualBosses("enderman", -100));
        assertThrows(IllegalStateException.class, () -> drops.adjustManualDrops("jc", -2));
        assertEquals("Enderman kills: 99", drops.adjustManualBosses("enderman", -1).summary());

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Judgement Core: 1 (1.01% - 1/99)", reloaded.partyReply(core));
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 98", reloaded.partyReply(since));
        reloaded.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        reloaded.observeChat("SLAYER QUEST COMPLETE!", 2);
        reloaded.observeChat("CRAZY RARE DROP! (Judgement Core)", 3);
        assertEquals("[Vellum] Judgement Core: 2 (2% - 1/50)", reloaded.partyReply(core));
        assertEquals("[Vellum] Judgement Core: 1 (1% - 1/100)", reloaded.adjustManualDrops("Judgement Core", -1).summary());
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 0", reloaded.partyReply(since));
        assertThrows(IllegalStateException.class, () -> reloaded.adjustManualDrops("jc", -1));
        reloaded.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 4);
        reloaded.observeChat("SLAYER QUEST COMPLETE!", 5);
        reloaded.adjustManualBosses("enderman", 5);
        reloaded.adjustManualDrops("jc", 1);
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 1", reloaded.partyReply(since));
        reloaded.adjustManualBosses("enderman", -5);
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 1", reloaded.partyReply(since));
    }

    @Test
    void convertsSavedManualWheelUnitsIntoWholeDrops() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        Files.writeString(file, """
                bossKills.wolf=24
                rateStart.wolf=8
                rateRecapExtra.wolf=151
                rateHistoricalDrops.hamsterwheel=10
                rateDropKills.wolf.hamsterwheel=1
                hamsterwheel=44
                naturespirit=1
                bowloffreshair=1
                goldentooth=33
                rateDropKills.wolf.goldentooth=2
                manualBosses.wolf=108
                manualDrops.hamsterwheel=68
                """);
        var drops = new SlayerDrops(file);
        drops.load();
        drops.seedRateHistory(SlayerRecap.Type.WOLF, 174, 174);
        drops.setManualDropTier(SlayerRecap.Type.WOLF, 5);
        String request = "Party > Player: !hw";
        assertEquals("[Vellum] Hamster Wheel: 112", drops.partyReply(request));
        assertEquals("[Vellum] Nature Spirit: 1 (0.35% - 1/283)", drops.partyReply("Party > Player: !nature"));
        assertEquals("[Vellum] Bowl of Fresh Air: 1 (0.35% - 1/283)", drops.partyReply("Party > Player: !bofa"));
        assertEquals("[Vellum] Golden Tooth: 33", drops.partyReply("Party > Player: !golden"));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        reloaded.setManualDropTier(SlayerRecap.Type.WOLF, 0);
        assertEquals("[Vellum] Hamster Wheel: 112", reloaded.partyReply(request));
        assertEquals("[Vellum] Hamster Wheel: 111", reloaded.adjustManualDrops("hw", -1).summary());
        assertEquals("[Vellum] Hamster Wheel: 112", reloaded.adjustManualDrops("hw", 1).summary());
    }

    @Test
    void acceptsAnExplicitStackSizeWhenTheTierDoesNotIdentifyOne() throws Exception {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.adjustManualBosses("wolf", 100);
        assertThrows(IllegalArgumentException.class, () -> drops.adjustManualDrops("hw", 4));
        assertEquals("[Vellum] Hamster Wheel: 8", drops.adjustManualDrops("hw", 8, 4).summary());
        assertEquals("[Vellum] Sven Packmaster since Hamster Wheel: 98", drops.partyReply("Party > Player: !since hw"));
        assertThrows(IllegalArgumentException.class, () -> drops.adjustManualDrops("hw", 3, 3));
        assertEquals("[Vellum] Hamster Wheel: 0", drops.adjustManualDrops("hw", -8).summary());
        assertEquals("[Vellum] Hamster Wheel: 3", drops.adjustManualDrops("hw", 3, 3).summary());
    }

    @Test
    void includesBossesAndSingleDropsTrackedBeforeUpgrading() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        Files.writeString(file, "judgementcore=3\nbossKills.enderman=1000\n");
        var drops = new SlayerDrops(file);
        drops.load();
        String request = "Party > Player: !jc";
        assertEquals("[Vellum] Judgement Core: 3 (0.3% - 1/333.33)", drops.partyReply(request));

        for (int i = 0; i < 700; i++) {
            drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 2L * i);
            drops.observeChat("SLAYER QUEST COMPLETE!", 2L * i + 1);
        }
        assertEquals("[Vellum] Judgement Core: 3 (0.18% - 1/566.67)", drops.partyReply(request));
        drops.observeChat("CRAZY RARE DROP! (Judgement Core)", 1_400);
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Judgement Core: 4 (0.24% - 1/425)", reloaded.partyReply(request));
    }

    @Test
    void seedsSavedSingleDropsFromRecapWithoutAddingOverlappingKillsOrStackQuantities() throws Exception {
        var recapFile = directory.resolve("wolf-recap.properties");
        Files.writeString(recapFile, "tier-IV=1\ntier-V=172\n");
        var recap = new SlayerRecap(SlayerRecap.Type.WOLF, recapFile);
        recap.load();
        var dropFile = directory.resolve("slayer-drops.properties");
        Files.writeString(dropFile, """
                bossKills.wolf=22
                rateStart.wolf=8
                everregeneratingheart=2
                hamsterwheel=40
                rateDropKills.wolf.hamsterwheel=1
                """);
        var drops = new SlayerDrops(dropFile);
        drops.load();
        drops.seedRateHistory(SlayerRecap.Type.WOLF, recap.trackedKills(), recap.trackedTierFiveKills());
        String heart = "Party > Player: !erh";
        String wheels = "Party > Player: !hw";
        assertEquals("[Vellum] Ever Regenerating Heart: 2 (1.16% - 1/86.5)", drops.partyReply(heart));
        assertEquals("[Vellum] Hamster Wheel: 40",
                drops.partyReply(wheels));
        assertEquals("[Vellum] Wolf Tooth: 0",
                drops.partyReply("Party > Player: !wolftooth"));
        String since = "Party > Player: !since plasma";
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 173", drops.partyReply(since));

        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("CRAZY RARE DROP! (Ever Regenerating Heart)", 3);
        drops.observeChat("RARE DROP! (4x Hamster Wheel)", 4);
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 174", drops.partyReply(since));
        drops.observeChat("CRAZY RARE DROP! (Plasma Nucleus)", 5);
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 0", drops.partyReply(since));
        drops.save();

        var reloaded = new SlayerDrops(dropFile);
        reloaded.load();
        reloaded.seedRateHistory(SlayerRecap.Type.WOLF, 180, 179);
        assertEquals("[Vellum] Ever Regenerating Heart: 3 (1.72% - 1/58)", reloaded.partyReply(heart));
        assertEquals("[Vellum] Hamster Wheel: 44",
                reloaded.partyReply(wheels));
        assertEquals("[Vellum] Sven Packmaster since Plasma Nucleus: 0", reloaded.partyReply(since));
    }

    @Test
    void recoversFourWheelDropsOnlyFromATierFiveRecap() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        Files.writeString(file, """
                bossKills.wolf=24
                rateStart.wolf=8
                rateRecapExtra.wolf=151
                hamsterwheel=44
                rateDropKills.wolf.hamsterwheel=1
                """);
        var drops = new SlayerDrops(file);
        drops.load();
        drops.seedRateHistory(SlayerRecap.Type.WOLF, 174, 173);
        assertEquals("[Vellum] Hamster Wheel: 44",
                drops.partyReply("Party > Player: !hw"));
        drops.seedRateHistory(SlayerRecap.Type.WOLF, 174, 174);
        assertEquals("[Vellum] Hamster Wheel: 44",
                drops.partyReply("Party > Player: !hw"));
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("RARE DROP! (4x Hamster Wheel)", 3);
        drops.save();
        var reloaded = new SlayerDrops(file);
        reloaded.load();
        reloaded.seedRateHistory(SlayerRecap.Type.WOLF, 175, 175);
        assertEquals("[Vellum] Hamster Wheel: 48",
                reloaded.partyReply("Party > Player: !hw"));
    }

    @Test
    void includesSavedGrizzlySalmonAfterTheRecapWasAlreadySeeded() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        Files.writeString(file, """
                bossKills.wolf=24
                rateStart.wolf=8
                rateRecapExtra.wolf=175
                grizzlysalmon=1
                """);
        var drops = new SlayerDrops(file);
        drops.load();
        drops.seedRateHistory(SlayerRecap.Type.WOLF, 199, 199);
        assertEquals("[Vellum] Grizzly Salmon: 1 (0.5% - 1/199)", drops.partyReply("Party > Player: !gs"));
        assertEquals("[Vellum] Wolf Tooth: 0", drops.partyReply("Party > Player: !wolftooth"));
    }

    @Test
    void countsOneBossWithHamsterWheelsEvenWhenItDropsSeveralItems() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String spawn = "SLAYER BOSS! The Sven Packmaster IV spawned!";
        String complete = "SLAYER QUEST COMPLETE!";
        drops.observeChat(spawn, 1);
        drops.observeChat(complete, 2);
        drops.observeChat("RARE DROP! (4x Hamster Wheel)", 3);
        drops.observeChat("RARE DROP! (2x Hamster Wheel)", 4);
        drops.observeChat(spawn, 5);
        drops.observeChat(complete, 6);
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 7);
        drops.observeChat(complete, 8);

        assertEquals("[Vellum] Hamster Wheel: 6", drops.partyReply("Party > Player: !hw"));
    }

    @Test
    void countsOnlyCompletedBossesOfTheDropTypeSinceTheLastDropAcrossReloads() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        Files.writeString(file, "judgementcore=3\n");
        var drops = new SlayerDrops(file);
        drops.load();
        String spawn = "SLAYER BOSS! The Voidgloom Seraph IV spawned!";
        String complete = "SLAYER QUEST COMPLETE!";
        String request = "Party > Player: !SiNcE Judgement Core";
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 0", drops.partyReply(request));
        assertEquals("[Vellum] Judgement Core: 3", drops.partyReply("Party > Player: !judge"));
        assertNull(drops.partyReply("Guild > Player: !since judge"));
        assertNull(drops.partyReply("Party > Player: !since unknown item"));

        drops.observeChat(spawn, 0);
        drops.observeChat(complete, 1);
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 1", drops.partyReply(request));
        drops.observeChat(spawn, 1);
        drops.observeChat("CRAZY RARE DROP! (Judgement Core)", 2);
        assertTrue(drops.observeChat(complete, 3));
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 0", drops.partyReply(request));
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 4);
        drops.observeChat(complete, 5);
        drops.observeChat(spawn, 6);
        drops.observeChat("SLAYER QUEST FAILED!", 7);
        drops.observeChat(spawn, 8);
        assertTrue(drops.observeChat(complete, 9));
        assertFalse(drops.observeChat(complete, 10));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 1",
                reloaded.partyReply("Party > Player: !since judge"));
        reloaded.observeChat(spawn, 11);
        reloaded.observeChat(complete, 12);
        reloaded.observeChat("CRAZY RARE DROP! (Judgement Core)", 13);
        assertEquals("[Vellum] Voidgloom Seraph since Judgement Core: 0", reloaded.partyReply(request));
    }

    @Test
    void usesTheMostTrackedEligibleBossForASharedDropUntilItDrops() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String request = "Party > Player: !since paragon shard";
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 3);
        drops.observeChat("SLAYER QUEST COMPLETE!", 4);
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 5);
        drops.observeChat("SLAYER QUEST COMPLETE!", 6);
        assertEquals("[Vellum] Voidgloom Seraph since Paragon Shard: 2", drops.partyReply(request));
        drops.observeChat("CRAZY RARE DROP! (Paragon Shard)", 7);
        assertEquals("[Vellum] Revenant Horror since Paragon Shard: 0", drops.partyReply(request));
    }

    @Test
    void confirmsACompletionWithoutASpawnUsingTheSlayerXpLine() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String xp = "   Blaze Slayer LVL 8 - Next LVL in 447,317 XP!";
        String request = "Party > Player: !since duplex";
        drops.observeChat("SLAYER BOSS! The Inferno Demonlord IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        drops.observeChat("CRAZY RARE DROP! (Enchanted Book (Duplex I))", 3);
        assertFalse(drops.observeChat(xp, 4));
        drops.observeChat("SLAYER QUEST STARTED!", 5);
        assertFalse(drops.observeChat("SLAYER QUEST COMPLETE!", 6));
        assertTrue(drops.observeChat(xp, 7));
        assertFalse(drops.observeChat(xp, 8));
        drops.observeChat("SLAYER QUEST STARTED!", 9);
        drops.observeChat("SLAYER QUEST COMPLETE!", 10);
        assertFalse(drops.observeChat(xp, 5_011));
        assertEquals("[Vellum] Inferno Demonlord since Duplex I: 1", drops.partyReply(request));
        drops.observeChat("SLAYER QUEST STARTED!", 5_012);
        drops.observeChat("SLAYER QUEST COMPLETE!", 5_013);
        assertTrue(drops.observeChat(xp, 5_014));
        assertTrue(drops.observeChat("CRAZY RARE DROP! (Enchanted Book (Duplex I))", 5_015));
        assertEquals("[Vellum] Inferno Demonlord since Duplex I: 0", drops.partyReply(request));
    }

    @Test
    void creditsEtherwarpMergerAnnouncedBeforeEndermanXpConfirmsTheKill() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String announcement = "CRAZY RARE DROP! (Etherwarp Merger) (+119 Magic Find)";
        String request = "Party > Player: !merger";
        drops.observeChat("SLAYER QUEST STARTED!", 1_000);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2_000);
        assertFalse(drops.observeChat("Party > Player: " + announcement, 2_001));
        assertFalse(drops.observeChat(announcement, 2_002));
        assertFalse(drops.observeChat("CRAZY RARE DROP! (Warden Heart)", 2_002));
        assertEquals("[Vellum] Etherwarp Merger: 0", drops.partyReply(request));
        assertTrue(drops.observeChat("Enderman Slayer LVL 9 - LVL MAXED OUT!", 2_003));
        assertEquals("[Vellum] Etherwarp Merger: 1 (100% - 1/1)", drops.partyReply(request));
        assertEquals("[Vellum] Warden Heart: 0", drops.partyReply("Party > Player: !heart"));
    }

    @Test
    void creditsOnlyRecentMatchingDropsWhenTheSpawnAnnouncementIsMissing() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String announcement = "CRAZY RARE DROP! (Etherwarp Merger) (+124\uE01A Magic Find)";
        String request = "Party > Player: !merger";
        drops.observeChat("SLAYER QUEST STARTED!", 1_000);
        drops.observeChat(announcement, 2_000);
        drops.observeChat("YOU COCOONED YOUR SLAYER BOSS", 3_000);
        drops.observeChat(announcement, 4_000);
        drops.observeChat("RARE DROP! (Summoning Eye)", 8_000);
        drops.observeChat("CRAZY RARE DROP! (Warden Heart)", 9_000);
        drops.observeChat("SLAYER QUEST COMPLETE!", 18_000);
        assertEquals("[Vellum] Etherwarp Merger: 0", drops.partyReply(request));
        drops.observeChat("CRAZY RARE DROP! (Warden Heart)", 20_000);
        assertTrue(drops.observeChat("Enderman Slayer LVL 9 - LVL MAXED OUT!", 20_001));
        assertEquals("[Vellum] Etherwarp Merger: 1 (100% - 1/1)", drops.partyReply(request));
        assertEquals("[Vellum] Warden Heart: 0", drops.partyReply("Party > Player: !heart"));
        assertEquals("[Vellum] Summoning Eye: 0 (0%)", drops.partyReply("Party > Player: !summoningeye"));
    }

    @Test
    void countsMaxedWolfSlayerCompletionsWithAndWithoutASpawn() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String xp = "   Wolf Slayer LVL 9 - LVL MAXED OUT!";
        drops.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 0);
        drops.observeChat("SLAYER QUEST COMPLETE!", 1_000);
        drops.observeChat("RARE DROP! (4x Hamster Wheel)", 1_001);
        assertFalse(drops.observeChat(xp, 1_002));
        drops.observeChat("SLAYER QUEST STARTED!", 1_003);
        drops.watchingInventory(6_001);
        assertFalse(drops.observeChat("SLAYER QUEST COMPLETE!", 25_000));
        assertTrue(drops.observeChat(xp, 25_001));
        assertFalse(drops.observeChat(xp, 25_002));
        drops.observeChat("SLAYER QUEST STARTED!", 25_003);
        drops.watchingInventory(30_001);
        assertFalse(drops.observeChat("SLAYER QUEST COMPLETE!", 50_000));
        assertTrue(drops.observeChat(xp, 50_001));

        assertEquals("[Vellum] Hamster Wheel: 4", drops.partyReply("Party > Player: !hw"));
        assertEquals("[Vellum] Sven Packmaster since Hamster Wheel: 2",
                drops.partyReply("Party > Player: !since hw"));
    }

    @Test
    void restoresTheLastDropWhenAnApparentSackDropWasAnInventoryTransfer() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        String spawn = "SLAYER BOSS! The Revenant Horror V spawned!";
        String complete = "SLAYER QUEST COMPLETE!";
        String request = "Party > Player: !since revflesh";
        drops.observeChat(spawn, 1);
        drops.observeInventory(Map.of(), 2, true);
        drops.observeChat(complete, 3);
        drops.observeInventory(Map.of("Revenant Flesh", 10), 4, true);
        drops.observeChat(spawn, 5);
        drops.observeChat(complete, 6);
        assertEquals("[Vellum] Revenant Horror since Revenant Flesh: 1", drops.partyReply(request));
        assertTrue(drops.observeSackAdditions("Added items:\n+10 Revenant Flesh", 7));
        assertEquals("[Vellum] Revenant Flesh: 20", drops.partyReply("Party > Player: !revflesh"));
        assertTrue(drops.observeInventory(Map.of(), 8, true));
        assertEquals("[Vellum] Revenant Horror since Revenant Flesh: 1", drops.partyReply(request));
        assertEquals("[Vellum] Revenant Flesh: 10", drops.partyReply("Party > Player: !revflesh"));
    }

    @Test
    void rollsBackSplitSackTransfersBeforeTheNextInventoryTick() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 1);
        drops.observeInventory(Map.of("Revenant Flesh", 10), 2, true);
        drops.observeChat("SLAYER QUEST COMPLETE!", 3);
        assertTrue(drops.observeSackAdditions("Added items:\n+5 Revenant Flesh", 4));
        assertTrue(drops.observeSackAdditions("Added items:\n+5 Revenant Flesh", 5));
        assertTrue(drops.observeInventory(Map.of(), 6, true));
        assertEquals("[Vellum] Revenant Flesh: 0", drops.partyReply("Party > Player: !revflesh"));
    }

    @Test
    void repliesToPartyRequestsWithSavedCounts() throws Exception {
        var file = directory.resolve("slayer-drops.properties");
        var drops = new SlayerDrops(file);
        assertEquals("[Vellum] Judgement Core: 0", drops.partyReply("Party > [MVP+] Player: !judge"));
        drops.observeChat("SLAYER BOSS! The ☠ Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("§6§lCRAZY RARE DROP! §r(Judgement Core) (+133% ✯ Magic Find)", 3));
        drops.save();

        var reloaded = new SlayerDrops(file);
        reloaded.load();
        assertEquals("[Vellum] Judgement Core: 1 (100% - 1/1)", reloaded.partyReply("Party > Player: !Judgement Core"));
        assertNull(reloaded.partyReply("Guild > Player: !judge"));
        assertNull(reloaded.partyReply("Party > Player: [Vellum] Judgement Core: 1"));
    }

    @Test
    void ignoresSboCommandsAndSinceAliasesFromTheHelpList() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        for (String command : ("help chim chimls stick relic dye feathers profit playtime mobs burrows mf stats "
                + "since inq king manti core corels wool woolls brain BRAIN").split(" ")) {
            assertNull(drops.partyReply("Party > Player: !" + command), command);
        }
        assertEquals("[Vellum] Big Brain III: 0", drops.partyReply("Party > Player: !Big Brain III"));
    }

    @Test
    void resolvesShortAliasesWithoutGuessingAmbiguousDrops() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Revenant Horror V spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("CRAZY RARE DROP! (Warden Heart)", 3));
        assertEquals("[Vellum] Warden Heart: 1 (100% - 1/1)", drops.partyReply("Party > Player: !heart"));
        assertEquals("[Vellum] Warden Heart: 1 (100% - 1/1)", drops.partyReply("Party > Player: !WARDEN"));
        assertEquals("[Vellum] Warden Heart: 1 (100% - 1/1)", drops.partyReply("Party > Player: !wh"));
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
        assertEquals("[Vellum] Duplex I: 1 (100% - 1/1)", drops.partyReply("Party > Player: !duplex"));
        assertEquals("[Vellum] Enchanted Blaze Powder: 1",
                drops.partyReply("Party > Player: !enchantedblazepowder"));
    }

    @Test
    void discardsOtherDropsDuringLongFightsAndFailedQuests() {
        var drops = new SlayerDrops(directory.resolve("slayer-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        assertFalse(drops.observeChat("RARE DROP! (Summoning Eye)", 2));
        assertTrue(drops.observeChat("SLAYER QUEST COMPLETE!", 2_000));
        assertTrue(drops.observeChat("RARE DROP! (Summoning Eye)", 2_001));
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 3_000);
        assertFalse(drops.observeChat("RARE DROP! (Summoning Eye)", 3_001));
        drops.observeChat("SLAYER QUEST FAILED!", 3_002);
        assertEquals("[Vellum] Summoning Eye: 1 (100% - 1/1)", drops.partyReply("Party > Player: !summoningeye"));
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
        assertEquals("[Vellum] Revenant Flesh: 1260", reloaded.partyReply("Party > Player: !revflesh"));
        assertEquals("[Vellum] Foul Flesh: 4", reloaded.partyReply("Party > Player: !foulflesh"));
        assertEquals("[Vellum] Wolf Tooth: 0", reloaded.partyReply("Party > Player: !wolftooth"));
    }

    @Test
    void inventoryRebaselineAndWorldResetDiscardUnattributedLoot() {
        var drops = new SlayerDrops(directory.resolve("all-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Riftstalker Bloodfiend V spawned!", 1);
        assertFalse(drops.observeInventory(Map.of("Coven Seal", 100), 2, true));
        drops.forgetInventory();
        assertFalse(drops.observeInventory(Map.of("Coven Seal", 200), 3, false));
        assertTrue(drops.observeChat("SLAYER QUEST COMPLETE!", 4));
        assertTrue(drops.observeInventory(Map.of("Coven Seal", 250), 5, true));
        drops.resetQuest();
        assertFalse(drops.observeSackAdditions("Added items:\n+100 Coven Seal", 6));
        assertEquals("[Vellum] Coven Seal: 50", drops.partyReply("Party > Player: !covenseal"));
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
        assertEquals("[Vellum] Revenant Flesh: 65", drops.partyReply("Party > Player: !revflesh"));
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
        assertEquals("[Vellum] Pointy Eye: 0", drops.partyReply("Party > Player: !pointy"));
        assertTrue(drops.observeChat("  SLAYER QUEST COMPLETE!", 36_000));
        assertFalse(drops.observeChat("  SLAYER QUEST COMPLETE!", 36_100));
        assertEquals("[Vellum] Pointy Eye: 1 (100% - 1/1)", drops.partyReply("Party > Player: !pointy"));
        assertEquals("[Vellum] Spirit Rune: 0 (0%)", drops.partyReply("Party > Player: !spiritrune"));
        assertEquals("[Vellum] Wolf Tooth: 0", drops.partyReply("Party > Player: !wolftooth"));
    }

    @Test
    void countsAnnouncedRunesWithTheirDisplayedLevel() {
        var drops = new SlayerDrops(directory.resolve("all-drops.properties"));
        drops.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 1);
        drops.observeChat("SLAYER QUEST COMPLETE!", 2);
        assertTrue(drops.observeChat("CRAZY RARE DROP! (◆ Enchant Rune I) (+156% ✯ Magic Find)", 3));
        assertEquals("[Vellum] Enchant Rune: 1 (100% - 1/1)", drops.partyReply("Party > Player: !enchantrune"));
    }
}
