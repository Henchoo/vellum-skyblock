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
                "Fastest fight 13.0s  •  All-time avg 17.0s",
                "Session avg fight 17.0s  •  Avg kill interval 31.0s",
                "Kills (session/all time)  •  I 0/0   II 0/0   III 1/1   IV 1/1"), recap.summary());

        recap.save();
        var reopened = new BlazeRecap(file);
        reopened.load();
        assertEquals(recap.summary().getFirst(), reopened.summary().getFirst());
        assertEquals("Session avg fight —  •  Avg kill interval —", reopened.summary().get(1));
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
        recap.resetSession();
        assertTrue(recap.summary().getLast().endsWith("IV 0/3"));
    }

    @Test
    void countsAnUntimedKillOnceAndIgnoresOtherSlayersAndFailures() {
        var recap = new BlazeRecap(directory.resolve("blaze.properties"));
        recap.observeSidebar(List.of("Slayer Quest", "Voidgloom Seraph IV", "Slay the boss!"), 0);
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 100));
        sidebar(recap, "II", "Slay the boss!", 200);
        assertFalse(recap.observeChat("Party > Player: SLAYER QUEST COMPLETE!", 300));
        assertFalse(recap.observeChat("SLAYER QUEST FAILED!", 400));
        sidebar(recap, "II", "Boss slain!", 500);
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 600));

        recap.observeChat("SLAYER QUEST STARTED!", 650);
        sidebar(recap, "II", "Slay the boss!", 700);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", 800));
        sidebar(recap, "II", "Boss slain!", 900);
        assertFalse(recap.observeChat("SLAYER QUEST COMPLETE!", 1000));
        assertTrue(recap.summary().getFirst().endsWith("All-time avg —"));
        assertTrue(recap.summary().getLast().contains("II 1/1"));
    }

    private static void kill(BlazeRecap recap, String tier, long start, long spawn, long kill) {
        recap.observeChat("  SLAYER QUEST STARTED!", start);
        sidebar(recap, tier, "0/3,000 Combat XP", start);
        sidebar(recap, tier, "Slay the boss!", spawn);
        assertTrue(recap.observeChat("  SLAYER QUEST COMPLETE!", kill));
    }

    private static void sidebar(BlazeRecap recap, String tier, String progress, long now) {
        recap.observeSidebar(List.of("Slayer Quest", "Inferno Demonlord " + tier, progress), now);
    }
}
