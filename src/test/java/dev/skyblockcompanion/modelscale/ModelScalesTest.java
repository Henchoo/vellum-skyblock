package dev.skyblockcompanion.modelscale;

import dev.skyblockcompanion.modelscale.ModelScales.Target;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelScalesTest {
    @TempDir
    Path directory;

    @Test
    void savesIndependentScalesAndClampsSliderValues() throws IOException {
        Path path = directory.resolve("config/model-scales.properties");
        ModelScales scales = new ModelScales(path);
        for (Target target : Target.values()) {
            assertEquals(100, scales.get(target));
        }

        scales.set(Target.SELF, 125);
        scales.set(Target.PLAYERS, 0);
        scales.set(Target.NPCS, 300);
        scales.save();

        ModelScales loaded = new ModelScales(path);
        assertEquals(125, loaded.get(Target.SELF));
        assertEquals(50, loaded.get(Target.PLAYERS));
        assertEquals(200, loaded.get(Target.NPCS));
    }

    @Test
    void fallsBackForMissingAndInvalidSettings() throws IOException {
        Path path = directory.resolve("model-scales.properties");
        Files.writeString(path, "self=bad\nplayers=160\n");

        ModelScales scales = new ModelScales(path);
        assertEquals(100, scales.get(Target.SELF));
        assertEquals(160, scales.get(Target.PLAYERS));
        assertEquals(100, scales.get(Target.NPCS));
    }
}
