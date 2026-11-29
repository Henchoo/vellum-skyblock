package dev.skyblockcompanion.helditem;

import dev.skyblockcompanion.settings.IntegerSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeldItemOptionTest {
    @TempDir
    Path directory;

    @Test
    void adjustsSwingDurationInTicks() {
        assertEquals(6, HeldItemOption.swingDuration(6, 0));
        assertEquals(600, HeldItemOption.swingDuration(6, 1));
        assertEquals(24, HeldItemOption.swingDuration(6, 25));
        assertEquals(6, HeldItemOption.swingDuration(6, 100));
        assertEquals(3, HeldItemOption.swingDuration(6, 200));
        assertEquals(1, HeldItemOption.swingDuration(1, 200));
        assertEquals(0, HeldItemOption.swingDuration(0, 25));
    }

    @Test
    void savesZeroScaleAndSwingSpeed() throws IOException {
        Path file = directory.resolve("held-item.properties");
        IntegerSettings<HeldItemOption> settings = new IntegerSettings<>(file, HeldItemOption.class);
        settings.set(HeldItemOption.SCALE, 0);
        settings.set(HeldItemOption.SWING_SPEED, 0);
        settings.save();

        IntegerSettings<HeldItemOption> saved = new IntegerSettings<>(file, HeldItemOption.class);
        assertEquals(0, saved.get(HeldItemOption.SCALE));
        assertEquals(0, saved.get(HeldItemOption.SWING_SPEED));
    }

    @Test
    void restoresSavedTransformsAndKeepsNeutralDefaultsForOtherOptions() throws IOException {
        Path file = directory.resolve("held-item.properties");
        IntegerSettings<HeldItemOption> settings = new IntegerSettings<>(file, HeldItemOption.class);
        settings.set(HeldItemOption.ROLL, -120);
        settings.set(HeldItemOption.X, -25);
        settings.set(HeldItemOption.Z, 99);
        settings.save();

        IntegerSettings<HeldItemOption> saved = new IntegerSettings<>(file, HeldItemOption.class);
        assertEquals(-120, saved.get(HeldItemOption.ROLL));
        assertEquals(0, saved.get(HeldItemOption.YAW));
        assertEquals(100, saved.get(HeldItemOption.SCALE));
        assertEquals(-25, saved.get(HeldItemOption.X));
        assertEquals(0, saved.get(HeldItemOption.Y));
        assertEquals(50, saved.get(HeldItemOption.Z));
    }
}
