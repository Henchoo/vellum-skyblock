package dev.vellum.accessorypower;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccessoryPowerTest {
    @Test
    void readsTotalFromMaxwellBreakdown() {
        assertTrue(AccessoryPower.isMaxwellMenu("(2/3) Accessory Bag Thaumaturgy"));
        assertEquals(OptionalInt.of(1234), AccessoryPower.fromSummary("Total: 1,234 Accessory Power"));
        assertEquals(OptionalInt.of(1234), AccessoryPower.fromSummary("Total: 1,234 Magical Power"));
        assertEquals(OptionalInt.empty(), AccessoryPower.fromSummary("+16 Accessory Power"));
    }
}
