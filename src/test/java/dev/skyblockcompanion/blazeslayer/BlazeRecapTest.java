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
        assertEquals(List.of(
                "Fastest fight 13.0s  •  All-time avg kill 17.0s",
                "Session avg kill 17.0s  •  Avg kill interval 31.0s",
                "Session avg spawn 12.0s  •  All-time avg spawn 12.0s",
                "Median spawn 12.0s  •  Median kill 17.0s  •  Bosses/hour 116.1",
                "Kills (session/all time)  •  I 0/0   II 0/0   III 1/1   IV 1/1"), recap.summary());

        recap.save();
        var reopened = new BlazeRecap(file);
        reopened.load();
        assertEquals(recap.summary().getFirst(), reopened.summary().getFirst());
        assertEquals("Session avg kill —  •  Avg kill interval —", reopened.summary().get(1));
        assertEquals("Session avg spawn —  •  All-time avg spawn 12.0s", reopened.summary().get(2));
        assertTrue(reopened.summary().getLast().endsWith("III 0/1   IV 0/1"));
    }

    @Test
    void skipsIntervalAcrossBreakButKeepsTheNextInterval() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 10_000, 30_000);
        kill(recap, "IV", 150_000, 160_000, 180_000);
        assertTrue(recap.summary().get(1).endsWith("Avg kill interval —"));
        kill(recap, "IV", 181_000, 190_000, 210_000);
        assertTrue(recap.summary().get(1).endsWith("Avg kill interval 30.0s"));
        assertEquals("Median spawn 10.0s  •  Median kill 20.0s  •  Bosses/hour 120.0", recap.summary().get(3));
        recap.resetSession();
        assertEquals("Median spawn —  •  Median kill —  •  Bosses/hour —", recap.summary().get(3));
        assertTrue(recap.summary().getLast().endsWith("IV 0/3"));
    }

    @Test
    void replaysTwoTierFourKillsFromLocalChat() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        kill(recap, "IV", 0, 34_000, 76_000);
        kill(recap, "IV", 76_000, 97_000, 138_000);
        assertEquals(List.of(
                "Fastest fight 41.0s  •  All-time avg kill 41.5s",
                "Session avg kill 41.5s  •  Avg kill interval 1m 02.0s",
                "Session avg spawn 27.5s  •  All-time avg spawn 27.5s",
                "Median spawn 27.5s  •  Median kill 41.5s  •  Bosses/hour 58.1",
                "Kills (session/all time)  •  I 0/0   II 0/0   III 0/0   IV 2/2"), recap.summary());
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
        assertEquals(List.of(
                "Fastest fight 41.0s  •  All-time avg kill 43.5s",
                "Session avg kill 43.5s  •  Avg kill interval 53.5s",
                "Session avg spawn 15.0s  •  All-time avg spawn 15.0s",
                "Median spawn 15.0s  •  Median kill 43.5s  •  Bosses/hour 67.3",
                "Kills (session/all time)  •  I 0/0   II 0/0   III 0/0   IV 2/2",
                "Unknown tier 1/1"), recap.summary());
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
        assertTrue(recap.summary().getFirst().endsWith("All-time avg kill 0.1s"));
        assertTrue(recap.summary().getLast().contains("II 1/1"));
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
