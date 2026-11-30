package dev.skyblockcompanion.blazeslayer;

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
        assertEquals(List.of("Session kills 2  •  Bosses/hour 116.1",
                "Session median spawn 12.0s  •  Median kill 17.0s",
                "All-time median spawn 12.0s  •  Median kill 17.0s"), recap.summary());

        recap.save();
        var reopened = new BlazeRecap(file);
        reopened.load();
        assertEquals(List.of("Session kills 0  •  Bosses/hour —",
                "Session median spawn —  •  Median kill —",
                "All-time median spawn 12.0s  •  Median kill 17.0s"), reopened.summary());
        kill(reopened, "IV", 0, 90_000, 120_000);
        assertEquals("Session median spawn 1m 30.0s  •  Median kill 30.0s", reopened.summary().get(1));
        assertEquals("All-time median spawn 14.0s  •  Median kill 21.0s", reopened.summary().getLast());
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
        assertTrue(recap.summary().getFirst().endsWith("Bosses/hour —"));
        kill(recap, "IV", 181_000, 190_000, 210_000);
        assertTrue(recap.summary().getFirst().endsWith("Bosses/hour 120.0"));
        assertEquals("Session median spawn 10.0s  •  Median kill 20.0s", recap.summary().get(1));
        recap.resetSession();
        assertEquals("Session median spawn —  •  Median kill —", recap.summary().get(1));
        assertTrue(recap.summary().getFirst().startsWith("Session kills 0 "));
    }

    @Test
    void replaysTwoTierFourKillsFromLocalChat() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 34_000, 76_000);
        kill(recap, "IV", 76_000, 97_000, 138_000);
        assertEquals(List.of("Session kills 2  •  Bosses/hour 58.1",
                "Session median spawn 27.5s  •  Median kill 41.5s",
                "All-time median spawn 27.5s  •  Median kill 41.5s"), recap.summary());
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
        assertEquals(List.of("Session kills 3  •  Bosses/hour 67.3",
                "Session median spawn 15.0s  •  Median kill 43.5s",
                "All-time median spawn 15.0s  •  Median kill 43.5s"), recap.summary());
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
        assertTrue(recap.summary().getLast().endsWith("Median kill 0.1s"));
        assertTrue(recap.summary().getFirst().startsWith("Session kills 1 "));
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
