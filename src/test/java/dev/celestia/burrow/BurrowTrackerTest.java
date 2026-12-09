package dev.celestia.burrow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class BurrowTrackerTest {
    private static final long HOUR = Duration.ofHours(1).toMillis();
    private static final long MINUTE = HOUR / 60;

    @Test
    void matchesProgressAndChainCompletionOnly() {
        assertTrue(BurrowTracker.isDigMessage("You dug out a Griffin Burrow! (1/4)"));
        assertTrue(BurrowTracker.isDigMessage("You finished the Griffin burrow chain! (10/10)"));
        assertFalse(BurrowTracker.isDigMessage("Danger! You dug out a Minos Hunter!"));
        assertTrue(BurrowTracker.isMobMessage("Danger! You dug out a Minos Hunter!"));
        assertFalse(BurrowTracker.isDigMessage("Party > Player: You dug out a Griffin Burrow! (1/4)"));
    }

    @Test
    void removesIdleTimeAndResumesAtTheNextDianaActivity() {
        var tracker = new BurrowTracker();
        tracker.record(0, true);
        tracker.record(MINUTE / 2, false);
        tracker.record(MINUTE, true);
        assertEquals(90_000, tracker.summarize(MINUTE + MINUTE / 2).elapsedMillis());
        assertEquals(new BurrowTracker.Summary(2, 120, MINUTE), tracker.summarize(5 * HOUR));
        tracker.record(5 * HOUR, true);
        assertEquals(new BurrowTracker.Summary(3, 180, MINUTE), tracker.summarize(5 * HOUR));
    }

    @Test
    void expiresDigsOnlyAfterThreeActiveHoursAndKeepsProvisionalDigsOnTimeout() {
        var tracker = new BurrowTracker();
        tracker.record(0, true);
        long interval = MINUTE / 2;
        for (long time = interval; time <= 3 * HOUR - interval; time += interval) {
            tracker.record(time, false);
        }
        assertEquals(0, tracker.summarize(3 * HOUR).count());
        assertEquals(1, tracker.summarize(4 * HOUR).count());
        tracker.record(4 * HOUR, false);
        tracker.record(4 * HOUR + interval, true);
        assertEquals(new BurrowTracker.Summary(1, 1.0 / 3, 3 * HOUR),
                tracker.summarize(4 * HOUR + interval));
    }

    @Test
    void preservesActiveTimeAcrossDisconnectAndRestart(@TempDir Path folder) throws IOException {
        var file = folder.resolve("burrows.txt");
        var tracker = new BurrowTracker();
        tracker.record(0, true);
        tracker.record(MINUTE / 2, true);
        tracker.pause(MINUTE);
        tracker.save(file);

        var restored = new BurrowTracker();
        restored.load(file);
        assertEquals(new BurrowTracker.Summary(2, 120, MINUTE), restored.summarize(5 * HOUR));
        restored.record(5 * HOUR, true);
        assertEquals(new BurrowTracker.Summary(3, 180, MINUTE), restored.summarize(5 * HOUR));
    }

    @Test
    void migratesLegacyDigsAndExcludesLongGaps(@TempDir Path folder) throws IOException {
        var file = folder.resolve("burrows.txt");
        Files.writeString(file, "1000\n1000\n31000\n361000\n391000\n");
        var tracker = new BurrowTracker();
        tracker.load(file);
        assertEquals(new BurrowTracker.Summary(4, 240, MINUTE), tracker.summarize(HOUR));
    }
}
