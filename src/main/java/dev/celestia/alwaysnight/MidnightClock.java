package dev.celestia.alwaysnight;

import net.minecraft.world.clock.ClockInstance;

public enum MidnightClock implements ClockInstance {
    INSTANCE;

    @Override public long totalTicks() { return 18000L; }
    @Override public float partialTick() { return 0; }
    @Override public float rate() { return 0; }
    @Override public boolean isPaused() { return true; }
}
