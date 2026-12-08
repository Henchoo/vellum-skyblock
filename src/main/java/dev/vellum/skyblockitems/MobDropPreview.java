package dev.vellum.skyblockitems;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;

final class MobDropPreview {
    private MobDropPreview() {}

    static Widget create(String model, Rectangle bounds) {
        if (model.isBlank()) return null;
        var level = Minecraft.getInstance().level;
        var id = Identifier.tryParse(model);
        if (level == null || id == null) return null;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null || !(type.create(level, EntitySpawnReason.COMMAND) instanceof LivingEntity mob)) {
            return null;
        }

        // This entity is only used to extract a render state and is never added to the level.
        int left = bounds.x + 27;
        int right = bounds.x + 91;
        int top = bounds.y + 16;
        int bottom = bounds.getMaxY() - 17;
        int scale = Math.max(1, (int) Math.min(28, Math.min(54 / mob.getBbWidth(), 38 / mob.getBbHeight())));
        return Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                InventoryScreen.extractEntityInInventoryFollowsMouse(
                        graphics, left, top, right, bottom, scale, 0, mouseX, mouseY, mob));
    }
}
