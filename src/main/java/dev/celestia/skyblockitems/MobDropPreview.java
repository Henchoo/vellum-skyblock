package dev.celestia.skyblockitems;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class MobDropPreview {
    private static final Logger LOGGER = LoggerFactory.getLogger(MobDropPreview.class);
    private static final int FALLBACK_SIZE = 16;
    private static final int FALLBACK_COLOR = 0xFFFF0000;
    private final String model;
    private final int centerX;
    private final int centerY;
    private boolean failed;

    MobDropPreview(String model, int centerX, int centerY) {
        this.model = model;
        this.centerX = centerX;
        this.centerY = centerY;
    }

    void draw(GuiGraphicsExtractor graphics, Runnable render) {
        if (!failed) {
            try {
                render.run();
                return;
            } catch (RuntimeException exception) {
                failed = true;
                LOGGER.error("Could not render REI mob preview for {}", model, exception);
            }
        }
        int x = centerX - FALLBACK_SIZE / 2;
        int y = centerY - FALLBACK_SIZE / 2;
        graphics.fill(x, y, x + FALLBACK_SIZE, y + FALLBACK_SIZE, FALLBACK_COLOR);
    }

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
        var preview = new MobDropPreview(model, (left + right) / 2, (top + bottom) / 2);
        return Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> preview.draw(graphics, () ->
                InventoryScreen.extractEntityInInventoryFollowsMouse(
                        graphics, left, top, right, bottom, scale, 0, mouseX, mouseY, mob)));
    }
}
