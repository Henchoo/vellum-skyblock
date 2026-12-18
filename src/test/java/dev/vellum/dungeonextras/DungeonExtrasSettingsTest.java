package dev.vellum.dungeonextras;

import dev.vellum.settings.DungeonSetting;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.impl.util.DefaultLanguageAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DungeonExtrasSettingsTest {
    @TempDir Path temporaryDirectory;

    @Test
    void savesTogglesAndOutlineColorIndependently() {
        Path path = temporaryDirectory.resolve("private.properties");
        var settings = new DungeonExtrasSettings(path);
        assertEquals(1, settings.blazeOverlap.value().getAsInt());
        assertEquals(1, settings.rngMeter.value().getAsInt());
        assertEquals(0xFF00F5FF, settings.blazeOverlapColor.value().getAsInt());

        settings.blazeOverlap.update().accept(0);
        settings.blazeOverlapColor.update().accept(0x7EFF8040);
        var reopened = new DungeonExtrasSettings(path);
        assertEquals(0, reopened.blazeOverlap.value().getAsInt());
        assertEquals(0x7EFF8040, reopened.blazeOverlapColor.value().getAsInt());
        assertEquals(1, reopened.rngMeter.value().getAsInt());

        reopened.rngMeter.update().accept(0);
        reopened.blazeOverlap.update().accept(1);
        var restored = new DungeonExtrasSettings(path);
        assertEquals(1, restored.blazeOverlap.value().getAsInt());
        assertEquals(0x7EFF8040, restored.blazeOverlapColor.value().getAsInt());
        assertEquals(0, restored.rngMeter.value().getAsInt());
    }

    @Test
    void loadsPreviouslySavedRgbAsOpaque() throws Exception {
        Path path = temporaryDirectory.resolve("legacy.properties");
        Files.writeString(path, "blaze_overlap_color=65280\n");
        var settings = new DungeonExtrasSettings(path);
        assertEquals(0xFF00FF00, settings.blazeOverlapColor.value().getAsInt());
    }

    @Test
    void fabricResolvesTheSettingsEntrypoints() throws Exception {
        String prefix = DungeonExtrasSettings.class.getName() + "::";
        assertSame(DungeonExtrasSettings.BLAZE_OVERLAP,
                DefaultLanguageAdapter.INSTANCE.create(null, prefix + "BLAZE_OVERLAP", DungeonSetting.class));
        assertSame(DungeonExtrasSettings.BLAZE_OVERLAP_COLOR,
                DefaultLanguageAdapter.INSTANCE.create(null, prefix + "BLAZE_OVERLAP_COLOR", DungeonSetting.class));
        assertSame(DungeonExtrasSettings.RNG_METER,
                DefaultLanguageAdapter.INSTANCE.create(null, prefix + "RNG_METER", DungeonSetting.class));
    }
}
