package dev.vellum.dungeons;

import dev.vellum.dungeons.PositionalMessages.Route;
import dev.vellum.dungeons.PositionalMessages.Trigger;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PositionalMessagesTest {
    @Test
    void triggersOnEntryAndRearmsWhenLeavingOrChangingWorlds() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(), tracker.enter(Route.PREDEV, 63.5, 129.01, 35.5));
        assertEquals(List.of(Trigger.I4), tracker.enter(Route.PREDEV, 63.5, 129, 35.5));
        assertEquals(List.of(), tracker.enter(Route.PREDEV, 63.5, 127, 35.5));
        assertEquals(List.of(), tracker.enter(Route.PREDEV, 63.5, 129.01, 35.5));
        assertEquals(List.of(Trigger.I4), tracker.enter(Route.PREDEV, 63.5, 127, 35.5));
        tracker.reset();
        assertEquals(List.of(Trigger.I4), tracker.enter(Route.PREDEV, 63.5, 127, 35.5));
        assertEquals(List.of(Trigger.SS), tracker.enter(Route.PREDEV, 108, 120, 94));
        assertEquals(List.of(Trigger.P5_MID), tracker.enter(Route.PREDEV, 54.5, 5, 76.5));
    }

    @Test
    void routeKeepsItsOwnRadiiAndAdditionalPositions() {
        var tracker = new PositionalMessages();
        assertEquals(List.of(Trigger.SS), tracker.enter(Route.PREDEV, 109.8, 120, 94));
        assertEquals(List.of(), tracker.enter(Route.DEVICES, 109.8, 120, 94));
        assertEquals(List.of(Trigger.EE2_SAFE), tracker.enter(Route.DEVICES, 69.5, 109, 121.5));
        assertEquals(List.of(Trigger.EE3_SAFE), tracker.enter(Route.DEVICES, 18.5, 121.5, 99.5));
        assertEquals(List.of(Trigger.MID), tracker.enter(Route.DEVICES, 54.5, 65, 76.5));
        assertEquals(List.of(Trigger.P5_MID), tracker.enter(Route.DEVICES, 54.5, 5, 76.5));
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
        assertEquals(List.of(Trigger.I4), tracker.enter(Route.DEVICES, 63.5, 127, 35.5));
        tracker.observeChat("[BOSS] Storm: Pathetic Maxor, just like expected.");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.SS), tracker.enter(Route.DEVICES, 108, 120, 94));
        tracker.observeChat("[BOSS] Goldor: Who dares trespass into my domain?");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.EE2), tracker.enter(Route.DEVICES, 58, 109, 131));
        tracker.observeChat("[BOSS] Necron: You went further than any human before, congratulations.");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.MID), tracker.enter(Route.DEVICES, 54.5, 65, 76.5));

        tracker.observeChat("   Team Score: 307 (S+)");
        tracker.observeChat("[BOSS] Necron: All this, for nothing...");
        assertFalse(tracker.inBossRun());
        tracker.resetRun();
        assertFalse(tracker.inBossRun());
        tracker.observeChat("[BOSS] Wither King: You... again?");
        assertTrue(tracker.inBossRun());
        assertEquals(List.of(Trigger.P5_MID), tracker.enter(Route.DEVICES, 54.5, 5, 76.5));
        tracker.observeChat("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        assertFalse(tracker.inBossRun());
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
        assertEquals("", reloaded.messageToSend(tracker.enter(Route.PREDEV, 63.5, 127, 35.5).getFirst()));
        assertEquals("At SS", reloaded.messageToSend(tracker.enter(Route.PREDEV, 108, 120, 94).getFirst()));

        reloaded.setEnabled(Trigger.I4, true);
        reloaded.save();
        var enabledAgain = new PositionMessageSettings(path);
        assertEquals("Ready at I4", enabledAgain.messageToSend(tracker.enter(Route.PREDEV, 63.5, 127, 35.5).getFirst()));
    }
}
