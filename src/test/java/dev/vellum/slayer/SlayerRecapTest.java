package dev.vellum.slayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SlayerRecapTest {
    @TempDir Path directory;

    @Test
    void timesObservedFightsAndKeepsTotalsAcrossSessions() throws IOException {
        var file = directory.resolve("blaze.properties");
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, file);
        kill(recap, "IV", 0, 10_000, 31_000);
        kill(recap, "IV", 35_000, 49_000, 62_000);
        assertEquals(List.of("Session  12.0s / 17.0s  ·  2 kills  ·  116.1/h",
                "All-time  12.0s / 17.0s  ·  2 kills  ·  116.1/h",
                "Best (10+ kills)  — / —"), recap.summary());

        recap.save();
        var reopened = new SlayerRecap(SlayerRecap.Type.BLAZE, file);
        reopened.load();
        assertEquals(List.of("Session  — / —  ·  0 kills  ·  —/h",
                "All-time  12.0s / 17.0s  ·  2 kills  ·  116.1/h",
                "Best (10+ kills)  — / —"), reopened.summary());
        kill(reopened, "IV", 0, 90_000, 120_000);
        assertTrue(reopened.summary().get(0).startsWith("Session  1m 30.0s / 30.0s  ·"));
        assertTrue(reopened.summary().get(1).startsWith("All-time  38.0s / 21.3s  ·"));
        var totals = new java.util.Properties();
        try (var reader = java.nio.file.Files.newBufferedReader(file)) {
            totals.load(reader);
        }
        assertEquals("13000", totals.getProperty("IV.fastest"));
        assertEquals("2", totals.getProperty("tier-IV"));
    }

    @Test
    void skipsIntervalAcrossBreakButKeepsTheNextInterval() {
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 10_000, 30_000);
        kill(recap, "IV", 150_000, 160_000, 180_000);
        assertTrue(recap.summary().getFirst().endsWith("—/h"));
        kill(recap, "IV", 181_000, 190_000, 210_000);
        assertTrue(recap.summary().getFirst().endsWith("120.0/h"));
        assertTrue(recap.summary().get(0).startsWith("Session  9.7s / 20.0s  ·"));
        recap.resetSession();
        assertTrue(recap.summary().get(0).startsWith("Session  — / —  ·"));
        assertTrue(recap.summary().getFirst().contains(" 0 kills "));
    }

    @Test
    void replaysTwoTierFourKillsFromLocalChat() {
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 34_000, 76_000);
        kill(recap, "IV", 76_000, 97_000, 138_000);
        assertEquals(List.of("Session  27.5s / 41.5s  ·  2 kills  ·  58.1/h",
                "All-time  27.5s / 41.5s  ·  2 kills  ·  58.1/h",
                "Best (10+ kills)  — / —"), recap.summary());
    }

    @Test
    void replaysCocoonAndCompletionWithoutSpawn() {
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, directory.resolve("blaze.properties"));
        spawn(recap, "IV", 0);
        assertFalse(recap.observeChat("  YOU COCOONED YOUR SLAYER BOSS", 41_000));
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", 48_000));
        assertFalse(recap.observeChat("   Blaze Slayer LVL 8 - Next LVL in 447,817 XP!", 48_000));
        recap.observeChat("  SLAYER QUEST STARTED!", 48_000);
        assertFalse(recap.observeChat("  SLAYER QUEST COMPLETE!", 94_000));
        assertFalse(recap.observeChat("   Blaze Slayer LVL 8 - Next LVL in 447,317 XP!", 94_000));
        kill(recap, "IV", 94_000, 109_000, 155_000);
        assertEquals(List.of("Session  15.0s / 43.5s  ·  2 kills  ·  —/h",
                "All-time  15.0s / 43.5s  ·  2 kills  ·  —/h",
                "Best (10+ kills)  — / —"), recap.summary());
    }

    @Test
    void announcesKillOnFirstSignalAndResetsForTheNextFight() {
        var recap = new SlayerRecap(SlayerRecap.Type.WOLF, directory.resolve("wolf.properties"));
        var notices = new ArrayList<SlayerRecap.KillTime>();
        recap.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1_000, notices::add);
        recap.observeChat("§aYour Slayer Kill gave you 200 HP healing for 10 seconds!", 7_200, notices::add);
        assertEquals(List.of(new SlayerRecap.KillTime("Packmaster Soul", 6_200)), notices);
        recap.observeChat("YOU COCOONED YOUR SLAYER BOSS", 8_000, notices::add);
        assertTrue(recap.observeChat("SLAYER QUEST COMPLETE!", 15_000, notices::add));
        assertEquals(1, notices.size());

        recap.observeChat("SLAYER QUEST STARTED!", 20_000, notices::add);
        recap.observeChat("SLAYER BOSS! The ☠ Sven Packmaster IV spawned!", 30_000, notices::add);
        recap.observeChat("SLAYER QUEST FAILED!", 34_000, notices::add);
        recap.observeChat("SLAYER QUEST COMPLETE!", 35_000, notices::add);
        assertEquals(1, notices.size());

        recap.observeChat("SLAYER QUEST STARTED!", 40_000, notices::add);
        recap.observeChat("SLAYER BOSS! The ☠ Sven Packmaster IV spawned!", 50_000, notices::add);
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 56_000, notices::add));
        assertEquals(List.of(new SlayerRecap.KillTime("Packmaster Soul", 6_200),
                new SlayerRecap.KillTime("Sven Packmaster IV", 6_000)), notices);
    }

    @Test
    void announcesCocoonImmediatelyWhenNoHealingMessageArrives() {
        var recap = new SlayerRecap(SlayerRecap.Type.WOLF, directory.resolve("wolf.properties"));
        var notices = new ArrayList<SlayerRecap.KillTime>();
        recap.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 1_000, notices::add);
        recap.observeChat("YOU COCOONED YOUR SLAYER BOSS", 6_500, notices::add);
        assertEquals(List.of(new SlayerRecap.KillTime("Packmaster Soul", 5_500)), notices);
        recap.observeChat("SLAYER QUEST COMPLETE!", 13_500, notices::add);
        assertEquals(1, notices.size());
    }

    @Test
    void replaysNumberedSvenSpawnWithSkullFromChat() {
        var recap = new SlayerRecap(SlayerRecap.Type.WOLF, directory.resolve("wolf.properties"));
        recap.observeChat("  SLAYER QUEST STARTED!", 0);
        recap.observeChat("SLAYER BOSS! The ☠ Sven Packmaster IV spawned!", 13_000);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", 19_000));
        recap.observeChat("   Wolf Slayer LVL 8 - Next LVL in 289,970 XP!", 19_000);
        assertEquals(" IV", recap.tierLabel());
        assertEquals("Session  13.0s / 6.0s  ·  1 kill  ·  —/h", recap.summary().getFirst());
    }

    @Test
    void replaysPackmasterSoulCompletionAndExcludesFailedTierFiveQuests() throws IOException {
        var file = directory.resolve("wolf.properties");
        var recap = new SlayerRecap(SlayerRecap.Type.WOLF, file);
        recap.observeChat("  SLAYER QUEST STARTED!", 0);
        recap.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 29_000);
        recap.observeChat("  SLAYER QUEST FAILED!", 40_000);
        assertEquals("", recap.tierLabel());

        recap.observeChat("  SLAYER QUEST STARTED!", 60_000);
        recap.observeChat("SLAYER BOSS! The ☠ Packmaster Soul spawned!", 93_000);
        recap.observeChat("  YOU COCOONED YOUR SLAYER BOSS", 122_000);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", 129_000));
        recap.observeChat("   Wolf Slayer LVL 8 - Next LVL in 299,470 XP!", 129_000);
        assertFalse(recap.observeChat("  SLAYER QUEST COMPLETE!", 129_100));
        assertEquals(" V", recap.tierLabel());
        assertEquals("Session  33.0s / 29.0s  ·  1 kill  ·  —/h", recap.summary().getFirst());
        recap.save();

        var reopened = new SlayerRecap(SlayerRecap.Type.WOLF, file);
        reopened.load();
        assertEquals(" V", reopened.tierLabel());
        assertEquals("All-time  33.0s / 29.0s  ·  1 kill  ·  —/h", reopened.summary().get(1));
    }

    @Test
    void countsCompletionOnceAndIgnoresOtherSlayersAndFailures() {
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, directory.resolve("blaze.properties"));
        recap.observeChat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 0);
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 100));
        spawn(recap, "II", 200);
        assertFalse(recap.observeChat("Party > Player: SLAYER QUEST COMPLETE!", 300));
        assertFalse(recap.observeChat("SLAYER QUEST FAILED!", 400));
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 600));

        spawn(recap, "II", 700);
        spawn(recap, "II", 750);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", 800));
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 1000));
        assertTrue(recap.summary().get(1).contains(" / 0.1s "));
        assertTrue(recap.summary().getFirst().contains(" 1 kill "));
    }

    @Test
    void combinesIntervalsAcrossSessionsWithoutCountingTimeBetweenThem() {
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 5_000, 10_000);
        kill(recap, "IV", 10_000, 20_000, 40_000);
        recap.resetSession();
        kill(recap, "IV", 900_000, 939_000, 940_000);
        kill(recap, "IV", 940_000, 990_000, 1_000_000);
        assertTrue(recap.summary().getFirst().endsWith("2 kills  ·  60.0/h"));
        assertEquals("Best (10+ kills)  — / —", recap.summary().getLast());
        assertTrue(recap.summary().get(1).endsWith("4 kills  ·  80.0/h"));
    }

    @Test
    void tracksIndependentFinalAveragesFromQualifyingSessions() throws IOException {
        var file = directory.resolve("blaze.properties");
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, file);
        for (int i = 0; i < 9; i++) kill(recap, "IV", i * 100_000L, i * 100_000L + 1000, i * 100_000L + 3000);
        assertTrue(recap.summary().getLast().endsWith("— / —"));
        kill(recap, "IV", 900_000, 901_000, 903_000);
        assertTrue(recap.summary().getLast().endsWith("1.0s / 2.0s"));
        recap.save();
        for (int i = 10; i < 21; i++) kill(recap, "IV", i * 100_000L, i * 100_000L + 3000, i * 100_000L + 7000);
        recap.save();
        var reopened = new SlayerRecap(SlayerRecap.Type.BLAZE, file);
        reopened.load();
        assertTrue(reopened.summary().getLast().endsWith("2.0s / 3.0s"));
        for (int i = 0; i < 10; i++) kill(reopened, "IV", i * 100_000L, i * 100_000L + 5000, i * 100_000L + 6000);
        reopened.resetSession();
        assertTrue(reopened.summary().getLast().endsWith("2.0s / 1.0s"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "ZOMBIE, Revenant Horror V", "SPIDER, Tarantula Broodfather V", "WOLF, Sven Packmaster IV",
            "ENDERMAN, Voidgloom Seraph IV", "VAMPIRE, Riftstalker Bloodfiend V", "BLAZE, Inferno Demonlord IV"
    })
    void creditsOnlyTheMatchingSlayer(SlayerRecap.Type expected, String boss) {
        for (var type : SlayerRecap.Type.values()) {
            var recap = new SlayerRecap(type, directory.resolve(type.command() + ".properties"));
            recap.observeChat("SLAYER QUEST STARTED!", 0);
            recap.observeChat("SLAYER BOSS! The " + boss + " spawned!", 2500);
            recap.observeChat("SLAYER QUEST COMPLETE!", 7500);
            assertEquals(type == expected ? "Session  2.5s / 5.0s  ·  1 kill  ·  —/h"
                    : "Session  — / —  ·  0 kills  ·  —/h", recap.summary().getFirst());
        }
    }

    @Test
    void promotesOnlyOnCompletionAndIgnoresLowerTiersAfterReload() throws IOException {
        var file = directory.resolve("blaze.properties");
        java.nio.file.Files.writeString(file, "tier-II=8\ntier-III=12\nfights=20\nfight-total=90000\n");
        var recap = new SlayerRecap(SlayerRecap.Type.BLAZE, file);
        recap.load();
        assertEquals("All-time  — / —  ·  12 kills  ·  —/h", recap.summary().get(1));
        spawn(recap, "IV", 0);
        recap.observeChat("SLAYER QUEST FAILED!", 1000);
        assertEquals(" III", recap.tierLabel());
        kill(recap, "III", 2000, 3000, 4000);
        kill(recap, "IV", 5000, 7000, 10000);
        assertEquals("Session  2.0s / 3.0s  ·  1 kill  ·  —/h", recap.summary().getFirst());
        recap.save();
        var reopened = new SlayerRecap(SlayerRecap.Type.BLAZE, file);
        reopened.load();
        spawn(reopened, "III", 11000);
        assertFalse(reopened.observeChat("SLAYER QUEST COMPLETE!", 12000));
        assertEquals(" IV", reopened.tierLabel());
        assertEquals("All-time  2.0s / 3.0s  ·  1 kill  ·  —/h", reopened.summary().get(1));
    }

    private static void kill(SlayerRecap recap, String tier, long start, long spawn, long kill) {
        recap.observeChat("  SLAYER QUEST STARTED!", start);
        spawn(recap, tier, spawn);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", kill));
    }

    private static void spawn(SlayerRecap recap, String tier, long now) {
        recap.observeChat("SLAYER BOSS! The Inferno Demonlord " + tier + " spawned!", now);
    }
}
