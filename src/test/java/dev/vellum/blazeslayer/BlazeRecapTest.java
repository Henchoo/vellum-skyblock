package dev.vellum.blazeslayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlazeRecapTest {
    @TempDir Path directory;

    @Test
    void timesObservedFightsAndKeepsTotalsAcrossSessions() throws IOException {
        var file = directory.resolve("blaze.properties");
        var recap = new BlazeRecap(file);
        kill(recap, "IV", 0, 10_000, 31_000);
        kill(recap, "III", 35_000, 49_000, 62_000);
        assertEquals(List.of("Session  12.0s / 17.0s  ·  2 kills  ·  116.1/h",
                "All-time  12.0s / 17.0s  ·  2 kills  ·  116.1/h",
                "Best (10+ kills)  — / —"), recap.summary());

        recap.save();
        var reopened = new BlazeRecap(file);
        reopened.load();
        assertEquals(List.of("Session  — / —  ·  0 kills  ·  —/h",
                "All-time  12.0s / 17.0s  ·  2 kills  ·  116.1/h",
                "Best (10+ kills)  — / —"), reopened.summary());
        kill(reopened, "IV", 0, 90_000, 120_000);
        assertTrue(reopened.summary().get(0).startsWith("Session  1m 30.0s / 30.0s  ·"));
        assertTrue(reopened.summary().get(1).startsWith("All-time  14.0s / 21.0s  ·"));
        var totals = new java.util.Properties();
        try (var reader = java.nio.file.Files.newBufferedReader(file)) {
            totals.load(reader);
        }
        assertEquals("13000", totals.getProperty("fastest"));
        assertEquals("1", totals.getProperty("tier-IV"));
    }

    @Test
    void skipsIntervalAcrossBreakButKeepsTheNextInterval() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 10_000, 30_000);
        kill(recap, "IV", 150_000, 160_000, 180_000);
        assertTrue(recap.summary().getFirst().endsWith("—/h"));
        kill(recap, "IV", 181_000, 190_000, 210_000);
        assertTrue(recap.summary().getFirst().endsWith("120.0/h"));
        assertTrue(recap.summary().get(0).startsWith("Session  10.0s / 20.0s  ·"));
        recap.resetSession();
        assertTrue(recap.summary().get(0).startsWith("Session  — / —  ·"));
        assertTrue(recap.summary().getFirst().contains(" 0 kills "));
    }

    @Test
    void replaysTwoTierFourKillsFromLocalChat() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 34_000, 76_000);
        kill(recap, "IV", 76_000, 97_000, 138_000);
        assertEquals(List.of("Session  27.5s / 41.5s  ·  2 kills  ·  58.1/h",
                "All-time  27.5s / 41.5s  ·  2 kills  ·  58.1/h",
                "Best (10+ kills)  — / —"), recap.summary());
    }

    @Test
    void replaysCocoonAndCompletionWithoutSpawn() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        spawn(recap, "IV", 0);
        assertFalse(recap.observeChat("  YOU COCOONED YOUR SLAYER BOSS", 41_000));
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", 48_000));
        assertFalse(recap.observeChat("   Blaze Slayer LVL 8 - Next LVL in 447,817 XP!", 48_000));
        recap.observeChat("  SLAYER QUEST STARTED!", 48_000);
        assertFalse(recap.observeChat("  SLAYER QUEST COMPLETE!", 94_000));
        assertTrue(recap.observeChat("   Blaze Slayer LVL 8 - Next LVL in 447,317 XP!", 94_000));
        kill(recap, "IV", 94_000, 109_000, 155_000);
        assertEquals(List.of("Session  15.0s / 43.5s  ·  3 kills  ·  67.3/h",
                "All-time  15.0s / 43.5s  ·  3 kills  ·  67.3/h",
                "Best (10+ kills)  — / —"), recap.summary());
    }

    @Test
    void countsCompletionOnceAndIgnoresOtherSlayersAndFailures() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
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
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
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
    void tracksIndependentFinalMediansFromQualifyingSessions() throws IOException {
        var file = directory.resolve("blaze.properties");
        var recap = new BlazeRecap(file);
        for (int i = 0; i < 9; i++) kill(recap, "IV", i * 100_000L, i * 100_000L + 1000, i * 100_000L + 3000);
        assertTrue(recap.summary().getLast().endsWith("— / —"));
        kill(recap, "IV", 900_000, 901_000, 903_000);
        assertTrue(recap.summary().getLast().endsWith("1.0s / 2.0s"));
        recap.save();
        for (int i = 10; i < 21; i++) kill(recap, "IV", i * 100_000L, i * 100_000L + 3000, i * 100_000L + 7000);
        recap.save();
        var reopened = new BlazeRecap(file);
        reopened.load();
        assertTrue(reopened.summary().getLast().endsWith("3.0s / 4.0s"));
        for (int i = 0; i < 10; i++) kill(reopened, "IV", i * 100_000L, i * 100_000L + 5000, i * 100_000L + 6000);
        reopened.resetSession();
        assertTrue(reopened.summary().getLast().endsWith("3.0s / 1.0s"));
    }

    private static void kill(BlazeRecap recap, String tier, long start, long spawn, long kill) {
        recap.observeChat("  SLAYER QUEST STARTED!", start);
        spawn(recap, tier, spawn);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", kill));
    }

    private static void spawn(BlazeRecap recap, String tier, long now) {
        recap.observeChat("SLAYER BOSS! The Inferno Demonlord " + tier + " spawned!", now);
    }
}
