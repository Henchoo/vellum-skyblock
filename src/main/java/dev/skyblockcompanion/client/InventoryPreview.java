package dev.skyblockcompanion.client;

import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

public final class InventoryPreview {
    private static final ScopedValue<LivingEntity> ENTITY = ScopedValue.newInstance();

    private InventoryPreview() {
    }

    public static <T> T extract(LivingEntity entity, Supplier<T> extractState) {
        return ScopedValue.where(ENTITY, entity).call(extractState::get);
    }

    public static boolean isExtracting(LivingEntity entity) {
        return ENTITY.isBound() && ENTITY.get() == entity;
    }
}
