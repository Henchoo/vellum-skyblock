package dev.celestia.skyblockitems;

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

final class SkyBlockKatCategory implements DisplayCategory<SkyBlockReiPlugin.RecipeDisplay> {
    private static final int COST_SPACING = 44;

    @Override
    public CategoryIdentifier<SkyBlockReiPlugin.RecipeDisplay> getCategoryIdentifier() {
        return SkyBlockReiPlugin.KAT;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("screen.celestia.rei.kat");
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(Items.BONE);
    }

    @Override
    public int getDisplayWidth(SkyBlockReiPlugin.RecipeDisplay display) {
        return Math.max(154, 12 + (display.getInputEntries().size() - 1) * COST_SPACING);
    }

    @Override
    public int getDisplayHeight() {
        return 95;
    }

    @Override
    public List<Widget> setupDisplay(SkyBlockReiPlugin.RecipeDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        int center = bounds.getCenterX();
        int y = bounds.y + 10;
        widgets.add(Widgets.createSlot(new Point(center - 48, y)).markInput()
                .entries(display.getInputEntries().getFirst()));
        widgets.add(Widgets.createArrow(new Point(center - 12, y)));
        var result = new Point(center + 32, y);
        widgets.add(Widgets.createResultSlotBackground(result));
        widgets.add(Widgets.createSlot(result).markOutput().disableBackground()
                .entries(display.getOutputEntries().getFirst()));
        widgets.add(Widgets.createLabel(new Point(center, bounds.y + 35),
                Component.translatable("screen.celestia.rei.kat_time",
                        formatTime(display.recipe.durationSeconds()))).centered());

        var costs = display.recipe.ingredients().subList(1, display.recipe.ingredients().size());
        if (!costs.isEmpty()) {
            widgets.add(Widgets.createLabel(new Point(center, bounds.y + 49),
                    Component.translatable("screen.celestia.rei.kat_base_cost")).centered());
        }
        for (int index = 0; index < costs.size(); index++) {
            var cost = costs.get(index);
            int x = center - (costs.size() - 1) * COST_SPACING / 2 + index * COST_SPACING;
            widgets.add(Widgets.createSlot(new Point(x - 8, bounds.y + 62)).markInput()
                    .entry(SkyBlockEntry.shopCost(cost)));
            String amount = cost.id().equals("SKYBLOCK_COIN") ? SkyBlockItemIcons.compactPrice(cost.count())
                    : String.format(Locale.US, "%,d", cost.count());
            widgets.add(Widgets.createLabel(new Point(x, bounds.y + 82),
                    Component.literal(amount)).centered());
        }
        return widgets;
    }

    private static String formatTime(int seconds) {
        var duration = Duration.ofSeconds(seconds);
        List<String> parts = new ArrayList<>(4);
        if (duration.toDays() > 0) parts.add(duration.toDays() + "d");
        if (duration.toHoursPart() > 0) parts.add(duration.toHoursPart() + "h");
        if (duration.toMinutesPart() > 0) parts.add(duration.toMinutesPart() + "m");
        if (duration.toSecondsPart() > 0 || parts.isEmpty()) parts.add(duration.toSecondsPart() + "s");
        return String.join(" ", parts);
    }
}
