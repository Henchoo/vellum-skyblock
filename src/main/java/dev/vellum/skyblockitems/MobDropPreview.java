package dev.vellum.skyblockitems;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class MobDropPreview {
    private static final Logger LOGGER = LoggerFactory.getLogger(MobDropPreview.class);
    private final Minecraft client;
    private final ClientLevel level;
    private final String model;
    private boolean failed;

    MobDropPreview(Minecraft client, ClientLevel level, String model) {
        this.client = client;
        this.level = level;
        this.model = model;
    }

    void draw(Runnable render) {
        if (failed) return;
        try {
            render.run();
        } catch (RuntimeException exception) {
            failed = true;
            LOGGER.error("Could not render REI mob preview for {}", model, exception);
            // World teardown can render another screen, so defer it until after rendering.
            client.schedule(() -> {
                if (client.level != level) return;
                var reason = Component.translatable("screen.vellum.rei.preview_error.message", model);
                var errorScreen = new DisconnectedScreen(null,
                        Component.translatable("screen.vellum.rei.preview_error.title"), reason);
                level.disconnect(reason);
                client.disconnect(errorScreen, false);
            });
        }
    }

    static Widget create(String model, Rectangle bounds) {
        if (model.isBlank()) return null;
        var client = Minecraft.getInstance();
        var level = client.level;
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
        var preview = new MobDropPreview(client, level, model);
        return Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> preview.draw(() ->
                InventoryScreen.extractEntityInInventoryFollowsMouse(
                        graphics, left, top, right, bottom, scale, 0, mouseX, mouseY, mob)));
    }
}
