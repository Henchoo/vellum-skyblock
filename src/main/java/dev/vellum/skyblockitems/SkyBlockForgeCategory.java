package dev.vellum.skyblockitems;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class SkyBlockForgeCategory implements DisplayCategory<SkyBlockReiPlugin.RecipeDisplay> {
    private static final int RING_LIMIT = 8;
    private static final int CENTER_Y = 47;

    @Override
    public CategoryIdentifier<SkyBlockReiPlugin.RecipeDisplay> getCategoryIdentifier() {
        return SkyBlockReiPlugin.FORGE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("SkyBlock Forge");
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(Items.ANVIL);
    }

    @Override
    public int getDisplayWidth(SkyBlockReiPlugin.RecipeDisplay display) {
        return Math.max(162, 82 + gridColumns(display.getInputEntries().size()) * 20);
    }

    @Override
    public int getDisplayHeight() {
        return 118;
    }

    @Override
    public List<Widget> setupDisplay(SkyBlockReiPlugin.RecipeDisplay display, Rectangle bounds) {
        var widgets = new ArrayList<Widget>();
        widgets.add(Widgets.createRecipeBase(bounds));
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
            graphics.fill(bounds.x + 5, bounds.y + 5, bounds.getMaxX() - 5, bounds.y + 90, 0xFF302522);
            graphics.fill(bounds.x + 5, bounds.y + 89, bounds.getMaxX() - 5, bounds.y + 91, 0xFF91593A);
        }));

        int count = display.getInputEntries().size();
        int centerX = (bounds.width - 62) / 2;
        if (count > 1 && count <= RING_LIMIT) {
            widgets.add(Widgets.createBurningFire(new Point(bounds.x + centerX - 7, bounds.y + CENTER_Y - 7))
                    .animationDurationTicks(25));
        }
        for (int index = 0; index < count; index++) {
            var position = inputPosition(count, index, centerX);
            widgets.add(Widgets.createSlot(new Point(bounds.x + position.x, bounds.y + position.y))
                    .markInput().entries(display.getInputEntries().get(index)));
        }

        var arrow = Widgets.createArrow(new Point(bounds.getMaxX() - 62, bounds.y + CENTER_Y - 8));
        widgets.add(arrow);
        var output = new Point(bounds.getMaxX() - 27, bounds.y + CENTER_Y - 8);
        widgets.add(Widgets.createResultSlotBackground(output));
        widgets.add(Widgets.createSlot(output).markOutput().disableBackground()
                .entries(display.getOutputEntries().getFirst()));
        if (display.recipe.durationSeconds() > 0) {
            String time = Duration.ofSeconds(display.recipe.durationSeconds()).toString().substring(2)
                    .toLowerCase(Locale.ROOT);
            var duration = Component.literal("Forge time " + time);
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 95), duration).centered());
            widgets.add(Widgets.createTooltip(arrow.getBounds(), duration));
        }
        if (!display.recipe.requirement().isBlank()) {
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 106),
                    SkyBlockItemIcons.text(display.recipe.requirement())).centered());
        }
        return widgets;
    }

    static Point inputPosition(int count, int index, int centerX) {
        if (count == 1) return new Point(centerX - 8, CENTER_Y - 8);
        if (count <= RING_LIMIT) {
            double angle = 2 * Math.PI * index / count - Math.PI / 2;
            return new Point(centerX - 8 + (int) Math.round(32 * Math.cos(angle)),
                    CENTER_Y - 8 + (int) Math.round(32 * Math.sin(angle)));
        }
        int columns = gridColumns(count);
        return new Point(centerX - (columns * 20 - 4) / 2 + index % columns * 20,
                CENTER_Y - 28 + index / columns * 20);
    }

    private static int gridColumns(int count) {
        return (count + 2) / 3;
    }
}
