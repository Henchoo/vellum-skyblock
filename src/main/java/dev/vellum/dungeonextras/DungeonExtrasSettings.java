package dev.vellum.dungeonextras;

import dev.vellum.settings.DungeonSetting;
import dev.vellum.settings.DungeonSetting.Control;
import dev.vellum.settings.IntegerSettings;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonExtrasSettings {
    private static final Logger LOGGER = LoggerFactory.getLogger(DungeonExtrasSettings.class);
    private static final String PREFIX = "screen.vellum_dungeon_extras.settings.";
    private static final String SETTINGS_RELEASE = "0.3.29";

    private enum Option implements IntegerSettings.Option {
        BLAZE_OVERLAP(1, 1),
        BLAZE_OVERLAP_COLOR(0xFFFFFF, 0x00F5FF),
        BLAZE_OVERLAP_ALPHA(0xFF, 0xFF),
        RNG_METER(1, 1);

        private final int max;
        private final int defaultValue;

        Option(int max, int defaultValue) {
            this.max = max;
            this.defaultValue = defaultValue;
        }

        @Override public int min() { return 0; }
        @Override public int max() { return max; }
        @Override public int defaultValue() { return defaultValue; }
    }

    private static final class Local {
        private static final DungeonExtrasSettings SETTINGS = new DungeonExtrasSettings(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-dungeon-extras.properties"));
    }

    public static final DungeonSetting BLAZE_OVERLAP = Local.SETTINGS.blazeOverlap;
    public static final DungeonSetting BLAZE_OVERLAP_COLOR = Local.SETTINGS.blazeOverlapColor;
    public static final DungeonSetting RNG_METER = Local.SETTINGS.rngMeter;

    private final IntegerSettings<Option> values;
    final DungeonSetting blazeOverlap = setting("blaze_overlap", Control.TOGGLE, Option.BLAZE_OVERLAP);
    final DungeonSetting blazeOverlapColor = new DungeonSetting(PREFIX + "blaze_overlap_color", SETTINGS_RELEASE,
            Control.COLOR, this::blazeOverlapArgb, this::setBlazeOverlapArgb);
    final DungeonSetting rngMeter = setting("rng_meter", Control.TOGGLE, Option.RNG_METER);

    DungeonExtrasSettings(Path path) {
        values = new IntegerSettings<>(path, Option.class);
    }

    private DungeonSetting setting(String key, Control control, Option option) {
        return new DungeonSetting(PREFIX + key, SETTINGS_RELEASE, control, () -> values.get(option), value -> {
            values.set(option, value);
            save();
        });
    }

    private int blazeOverlapArgb() {
        return values.get(Option.BLAZE_OVERLAP_ALPHA) << 24 | values.get(Option.BLAZE_OVERLAP_COLOR);
    }

    private void setBlazeOverlapArgb(int color) {
        values.set(Option.BLAZE_OVERLAP_ALPHA, color >>> 24);
        values.set(Option.BLAZE_OVERLAP_COLOR, color & 0xFFFFFF);
        save();
    }

    private void save() {
        try {
            values.save();
        } catch (IOException exception) {
            LOGGER.warn("Could not save local dungeon settings", exception);
        }
    }
}
