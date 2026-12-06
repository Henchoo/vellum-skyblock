package dev.vellum.slotlocking;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Properties;
import org.junit.jupiter.api.Test;

class SlotRulesTest {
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
        assertEquals(new SlotRules.Swap(12, 4), reopened.swap(12));
        assertEquals(new SlotRules.Swap(12, 4), reopened.swap(4));
        reopened.toggleLock(4);
        assertNull(reopened.swap(12));
        assertNull(reopened.swap(4));
        reopened.toggleLock(4);
        assertNotNull(reopened.swap(12));

        reopened.bind(13, 4);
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
