package dev.celestia.slotlocking;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Properties;
import org.junit.jupiter.api.Test;

class SlotRulesTest {
    @Test
    void leftClickUnbindsEitherEndAndDoesNotToggleLockOnRelease() {
        var rules = new SlotRules(new Properties());
        for (int slot : new int[] {12, 4}) {
            rules.bind(12, 4);
            var edit = new SlotEdit();
            edit.press(0);
            edit.click(slot, false, rules);
            assertEquals(-1, rules.partner(12));
            assertEquals(-1, rules.partner(4));
            assertEquals(-1, edit.source());
            assertFalse(edit.release(100));
        }
    }

    @Test
    void holdAndClickBothSlotsThenSwapFromEitherEnd() {
        var stored = new Properties();
        var rules = new SlotRules(stored);
        var edit = new SlotEdit();
        edit.press(0);
        edit.click(12, false, rules);
        edit.click(4, false, rules);
        assertFalse(edit.release(150));

        var reopened = new SlotRules(stored);
        assertEquals(new SlotRules.Swap(12, 4), reopened.swap(12, true));
        assertEquals(new SlotRules.Swap(12, 4), reopened.swap(4, true));
        reopened.toggleLock(4);
        assertNull(reopened.swap(12, true));
        assertNull(reopened.swap(4, true));
        assertEquals(new SlotRules.Swap(12, 4), reopened.swap(4, false));
        reopened.toggleLock(4);
        assertNotNull(reopened.swap(12, true));

        edit.press(200);
        edit.click(13, false, reopened);
        edit.click(4, false, reopened);
        assertFalse(edit.release(250));
        assertEquals(-1, reopened.partner(12));
        reopened.unlink(4);
        assertEquals(-1, reopened.partner(13));
    }

    @Test
    void tapRequiresAnUnusedShortPressAndReleaseClearsSelection() {
        var edit = new SlotEdit();
        var rules = new SlotRules(new Properties());
        edit.press(100);
        edit.press(150); // Repeat must not restart the timer.
        assertFalse(edit.release(400));

        edit.press(500);
        edit.click(15, false, rules);
        assertFalse(edit.release(550));
        assertEquals(-1, edit.source());

        var reopened = new SlotEdit();
        reopened.press(600);
        reopened.click(2, false, rules);
        reopened.release(650);
        assertEquals(-1, rules.partner(2));

        reopened.press(700);
        assertTrue(reopened.release(760));
    }
}
