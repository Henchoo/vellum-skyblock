package dev.skyblockcompanion.helditem;

import dev.skyblockcompanion.settings.IntegerSettings;

public enum HeldItemOption implements IntegerSettings.Option {
    ROLL(-180, 180, 0),
    YAW(-180, 180, 0),
    PITCH(-180, 180, 0),
    SCALE(0, 200, 100),
    X(-50, 50, 0),
    Y(-50, 50, 0),
    Z(-50, 50, 0),
    SWING_SPEED(0, 200, 100),
    IGNORE_HASTE(0, 1, 0);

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

    public static int swingDuration(int duration, int speed) {
        if (duration <= 0 || speed == 0 || speed == SWING_SPEED.defaultValue()) {
            return duration;
        }
        return (int) Math.clamp(Math.round(duration * 100.0 / speed), 1, Integer.MAX_VALUE);
    }
}
