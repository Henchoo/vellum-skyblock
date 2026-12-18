package dev.vellum.client;

import dev.vellum.burrow.BurrowTracker;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BurrowClientTest extends HeadlessScreenTest {
    @Test
    void showsOneVellumSummaryForTrackedDigs() {
        var tracker = new BurrowTracker();
        tracker.record(0, true);
        tracker.record(30_000, false);
        tracker.record(60_000, true);
        var messages = new ArrayList<Component>();

        BurrowClient.showSummary(messages::add, tracker.summarize(60_000));

        assertEquals(1, messages.size());
        assertEquals("[Vellum] Burrows: 2 (120.00/h)", messages.getFirst().getString());
    }

    @Test
    void waitsForOneMinuteBeforeShowingARate() {
        var messages = new ArrayList<Component>();
        BurrowClient.showSummary(messages::add, new BurrowTracker.Summary(1, 120, 30_000));
        assertEquals("[Vellum] Burrows: 1 (rate available after 1 minute of active time)",
                messages.getFirst().getString());
    }
}
