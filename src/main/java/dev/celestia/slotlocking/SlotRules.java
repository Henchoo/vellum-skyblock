package dev.celestia.slotlocking;

import java.util.Properties;

public final class SlotRules {
    private final Properties slots;

    public SlotRules(Properties slots) {
        this.slots = slots;
    }

    public boolean locked(int slot) {
        return Boolean.parseBoolean(slots.getProperty("lock." + slot));
    }

    public void toggleLock(int slot) {
        String key = "lock." + slot;
        if (locked(slot)) slots.remove(key);
        else slots.setProperty(key, "true");
    }

    public void bind(int inventory, int hotbar) {
        if (inventory < 9 || inventory >= 36 || hotbar < 0 || hotbar >= 9) return;
        unlink(hotbar);
        slots.setProperty("bind." + inventory, Integer.toString(hotbar));
    }

    public void unlink(int slot) {
        int other = partner(slot);
        if (other >= 0) slots.remove("bind." + Math.max(slot, other));
    }

    public int partner(int slot) {
        if (slot >= 9 && slot < 36) {
            String value = slots.getProperty("bind." + slot, "");
            return value.length() == 1 && value.charAt(0) >= '0' && value.charAt(0) <= '8'
                    ? value.charAt(0) - '0' : -1;
        }
        if (slot >= 0 && slot < 9) {
            for (int inventory = 9; inventory < 36; inventory++) {
                if (partner(inventory) == slot) return inventory;
            }
        }
        return -1;
    }

    public record Swap(int inventory, int hotbar) {}

    public Swap swap(int clicked, boolean enforceLocks) {
        int other = partner(clicked);
        if (other < 0 || enforceLocks && (locked(clicked) || locked(other))) return null;
        return new Swap(Math.max(clicked, other), Math.min(clicked, other));
    }
}
