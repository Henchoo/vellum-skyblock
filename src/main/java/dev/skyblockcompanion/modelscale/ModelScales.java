package dev.skyblockcompanion.modelscale;

import dev.skyblockcompanion.settings.IntegerSettings;

import java.io.IOException;
import java.nio.file.Path;

public final class ModelScales {
    public enum Target implements IntegerSettings.Option {
        SELF, PLAYERS, NPCS;

        @Override public int min() { return MIN; }
        @Override public int max() { return MAX; }
        @Override public int defaultValue() { return DEFAULT; }
    }

    public static final int MIN = 50;
    public static final int MAX = 200;
    public static final int DEFAULT = 100;

    private final IntegerSettings<Target> settings;

    public ModelScales(Path path) {
        settings = new IntegerSettings<>(path, Target.class);
    }

    public int get(Target target) {
        return settings.get(target);
    }

    public void set(Target target, int percent) {
        settings.set(target, percent);
    }

    public void save() throws IOException {
        settings.save();
    }
}
