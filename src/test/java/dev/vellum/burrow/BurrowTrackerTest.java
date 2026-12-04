package dev.vellum.burrow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class BurrowTrackerTest {
    private static final long HOUR = Duration.ofHours(1).toMillis();

    @Test
    void matchesProgressAndChainCompletionOnly() {
        assertTrue(BurrowTracker.isDigMessage("You dug out a Griffin Burrow! (1/4)"));
        assertTrue(BurrowTracker.isDigMessage("You finished the Griffin burrow chain! (10/10)"));
        assertFalse(BurrowTracker.isDigMessage("Danger! You dug out a Minos Hunter!"));
        assertFalse(BurrowTracker.isDigMessage("Party > Player: You dug out a Griffin Burrow! (1/4)"));
    }

    @Test
    void usesElapsedTimeUntilTheWindowFillsAndExpiresOldDigs() {
        var tracker = new BurrowTracker();
        tracker.record(0);
        tracker.record(HOUR / 2);
        assertEquals(new BurrowTracker.Summary(2, 4, HOUR / 2), tracker.summarize(HOUR / 2));
        assertEquals(new BurrowTracker.Summary(1, 1.0 / 3, 3 * HOUR), tracker.summarize(3 * HOUR));
        assertEquals(new BurrowTracker.Summary(0, 0, 0), tracker.summarize(4 * HOUR));
        tracker.record(4 * HOUR);
        assertEquals(new BurrowTracker.Summary(1, 1, HOUR), tracker.summarize(5 * HOUR));
    }

    @Test
    void restoresOnlyRecentDigsAndPreservesTheRate(@TempDir Path folder) throws IOException {
        var file = folder.resolve("burrows.txt");
        var tracker = new BurrowTracker();
        tracker.record(0);
        tracker.record(2 * HOUR);
        tracker.save(file);

        var restored = new BurrowTracker();
        restored.load(file, 3 * HOUR);
        assertEquals(tracker.summarize(3 * HOUR), restored.summarize(3 * HOUR));
        assertEquals(1, restored.summarize(3 * HOUR).count());
    }
}
