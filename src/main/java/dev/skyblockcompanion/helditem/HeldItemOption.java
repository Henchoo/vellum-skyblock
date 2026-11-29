package dev.skyblockcompanion.helditem;

import dev.skyblockcompanion.settings.IntegerSettings;

public enum HeldItemOption implements IntegerSettings.Option {
    ROLL(-180, 180, 0),
    YAW(-180, 180, 0),
    SCALE(50, 200, 100),
    X(-50, 50, 0),
    Y(-50, 50, 0),
    Z(-50, 50, 0);

    private final int min;
    private final int max;
    private final int defaultValue;

    HeldItemOption(int min, int max, int defaultValue) {
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
    }

    @Override public int min() { return min; }
    @Override public int max() { return max; }
    @Override public int defaultValue() { return defaultValue; }
}
