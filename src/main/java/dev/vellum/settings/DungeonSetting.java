package dev.vellum.settings;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public record DungeonSetting(String translationKey, String addedInVersion, Control control,
                             IntSupplier value, IntConsumer update) {
    public enum Control { TOGGLE, COLOR }
}
