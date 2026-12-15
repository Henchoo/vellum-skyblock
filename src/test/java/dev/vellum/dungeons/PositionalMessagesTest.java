package dev.vellum.dungeons;

import dev.vellum.dungeons.PositionalMessages.Trigger;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PositionalMessagesTest {
    @Test
    void triggersOncePerRunAndRearmsWhenTheRunResets() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(), enter(tracker, 63.5, 129.01, 35.5));
        assertEquals(List.of(Trigger.I4), enter(tracker, 63.5, 129, 35.5));
        assertEquals(List.of(), enter(tracker, 63.5, 127, 35.5));
        assertEquals(List.of(), enter(tracker, 63.5, 129.01, 35.5));
        assertEquals(List.of(), enter(tracker, 63.5, 127, 35.5));
        tracker.resetRun();
        assertEquals(List.of(Trigger.I4), enter(tracker, 63.5, 127, 35.5));
        assertEquals(List.of(Trigger.SS), enter(tracker, 108, 120, 94));
        assertEquals(List.of(Trigger.P5_MID), enter(tracker, 54.5, 5, 76.5));
    }

    @Test
    void triggersAtSpotsFromBothFormerRoutesInTheSameRun() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(Trigger.SS), enter(tracker, 109.8, 120, 94));
        assertEquals(List.of(Trigger.EE2_SAFE), enter(tracker, 69.5, 109, 121.5));
        assertEquals(List.of(Trigger.EE3_SAFE), enter(tracker, 18.5, 121.5, 99.5));
        assertEquals(List.of(Trigger.OUTSIDE_CORE), enter(tracker, 54.5, 115, 52.5));
        assertEquals(List.of(Trigger.P4), enter(tracker, 54.5, 64, 114.5));
        assertEquals(List.of(Trigger.MID), enter(tracker, 54.5, 65, 76.5));
    }

    @Test
    void announcesOnceWhileMovingThroughOverlappingSpotsForOneCallout() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(Trigger.ARROWS), enter(tracker, 0, 120, 77.5));
        assertEquals(List.of(), enter(tracker, -2, 120, 77.5));
        assertEquals(List.of(), enter(tracker, -3, 120, 77.5));
        assertEquals(List.of(), enter(tracker, -2, 120, 77.5));
    }

    @Test
    void sharesOneAnnouncementAcrossSeparateSpotsForTheSameCallout() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(Trigger.EE2_SAFE), enter(tracker, 69.5, 109, 121.5));
        assertEquals(List.of(), enter(tracker, 67.5, 109, 121.5));
        assertEquals(List.of(), enter(tracker, 48.5, 109, 121.5));
    }

    @Test
    void overlappingCoreSpotsChooseTheNearestCallout() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(Trigger.OUTSIDE_CORE), enter(tracker, 54.5, 115, 51.75));
        assertEquals(List.of(), enter(tracker, 54.5, 115, 51.75));
        assertEquals(List.of(Trigger.CORE), enter(tracker, 54.5, 115, 51.4));
        assertEquals(List.of(), enter(tracker, 54.5, 115, 51.75));
        assertEquals(List.of(), enter(tracker, 54.5, 115, 50.5));
    }

    @Test
    void overlappingCoreSpotsSkipMutedCallouts(@TempDir Path directory) {
        var tracker = new PositionalMessages();
        var settings = new PositionMessageSettings(directory.resolve("position.properties"));
        settings.setEnabled(Trigger.OUTSIDE_CORE, false);
        assertEquals(List.of(Trigger.CORE), tracker.enter(54.5, 115, 51.75,
                trigger -> !settings.messageToSend(trigger).isBlank()));
        assertEquals(List.of(), tracker.enter(54.5, 115, 51.75,
                trigger -> !settings.messageToSend(trigger).isBlank()));

        tracker.resetRun();
        settings.setEnabled(Trigger.OUTSIDE_CORE, true);
        settings.set(Trigger.OUTSIDE_CORE, "");
        assertEquals(List.of(Trigger.CORE), tracker.enter(54.5, 115, 51.75,
                trigger -> !settings.messageToSend(trigger).isBlank()));
    }

    @Test
    void recognizesBossPhasesWithoutASidebarAndStopsAfterTheRun() {
        var tracker = new PositionalMessages();
        assertFalse(tracker.inBossRun());
        tracker.observeChat("[BOSS] Sadan: I am the ruler of these lands.");
        assertFalse(tracker.inBossRun());
        tracker.observeChat("Party > Player: [BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        assertFalse(tracker.inBossRun());

        tracker.observeChat("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.I4), enter(tracker, 63.5, 127, 35.5));
        tracker.observeChat("[BOSS] Storm: Pathetic Maxor, just like expected.");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.SS), enter(tracker, 108, 120, 94));
        tracker.observeChat("[BOSS] Goldor: Who dares trespass into my domain?");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.EE2), enter(tracker, 58, 109, 131));
        tracker.observeChat("[BOSS] Necron: You went further than any human before, congratulations.");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.MID), enter(tracker, 54.5, 65, 76.5));

        tracker.observeChat("   Team Score: 307 (S+)");
        tracker.observeChat("[BOSS] Necron: All this, for nothing...");
        assertFalse(tracker.inBossRun());
        tracker.resetRun();
        assertFalse(tracker.inBossRun());
        tracker.observeChat("[BOSS] Wither King: You... again?");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.P5_MID), enter(tracker, 54.5, 5, 76.5));
        tracker.observeChat("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        assertFalse(tracker.inBossRun());
    }

    private static List<Trigger> enter(PositionalMessages tracker, double x, double y, double z) {
        return tracker.enter(x, y, z, trigger -> true);
    }

    @Test
    void savesEditedTextAndMuteChoices(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("position.properties");
        var settings = new PositionMessageSettings(path);
        assertEquals("At I4", settings.get(Trigger.I4));
        settings.set(Trigger.I4, " Leap to I4! ");
        settings.set(Trigger.SS, "");
        settings.save();
        var reloaded = new PositionMessageSettings(path);
        assertEquals("Leap to I4!", reloaded.get(Trigger.I4));
        assertEquals("", reloaded.get(Trigger.SS));
        assertTrue(reloaded.enabled(Trigger.SS));
        assertEquals("", reloaded.messageToSend(Trigger.SS));
    }

    @Test
    void togglesOneCalloutAcrossReloadAndReentry(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("position.properties");
        var settings = new PositionMessageSettings(path);
        assertTrue(settings.enabled(Trigger.I4));
        settings.set(Trigger.I4, "Ready at I4");
        settings.setEnabled(Trigger.I4, false);
        settings.save();

        var reloaded = new PositionMessageSettings(path);
        var tracker = new PositionalMessages();
        assertFalse(reloaded.enabled(Trigger.I4));
        assertEquals("Ready at I4", reloaded.get(Trigger.I4));
        assertEquals(List.of(), tracker.enter(63.5, 127, 35.5,
                trigger -> !reloaded.messageToSend(trigger).isBlank()));
        assertEquals("At SS", reloaded.messageToSend(enter(tracker, 108, 120, 94).getFirst()));

        reloaded.setEnabled(Trigger.I4, true);
        reloaded.save();
        var enabledAgain = new PositionMessageSettings(path);
        assertEquals("Ready at I4", enabledAgain.messageToSend(enter(tracker, 63.5, 127, 35.5).getFirst()));
    }
}
