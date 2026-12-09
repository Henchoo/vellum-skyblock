package dev.celestia.slotlocking;

public final class SlotEdit {
    private static final long TAP_MILLIS = 250;

    private long pressedAt;
    private boolean held;
    private boolean used;
    private int source = -1;

    public void press(long now) {
        if (held()) return;
        pressedAt = now;
        held = true;
        used = false;
    }

    public boolean held() {
        return held;
    }

    public boolean release(long now) {
        boolean tap = held() && !used && now - pressedAt <= TAP_MILLIS;
        held = false;
        source = -1;
        return tap;
    }

    public int source() {
        return source;
    }

    public void click(int slot, boolean unlink, SlotRules rules) {
        used = true;
        if (!unlink && slot >= 0 && slot < 9 && source >= 0) {
            rules.bind(source, slot);
            source = -1;
        } else if (unlink || rules.partner(slot) >= 0) {
            rules.unlink(slot);
            if (source == slot) source = -1;
        } else if (slot >= 9 && slot < 36) {
            source = slot;
        }
    }
}
