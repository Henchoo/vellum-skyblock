package dev.skyblockcompanion.settings;

import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.helditem.HeldItemOption;
import dev.skyblockcompanion.modelscale.ModelScales;
import dev.skyblockcompanion.modelscale.ModelScales.Target;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.Locale;

public final class SettingsScreen extends SliderSettingsScreen {
    private static final int ROW_SPACING = 22;
    private static final int HEADING_SPACING = 14;
    private static final int COLUMN_GAP = 8;
    private static final Component PLAYER_SIZING = Component.translatable("screen.skyblock_companion.settings.player_sizing");
    private static final Component HELD_ITEM = Component.translatable("screen.skyblock_companion.held_item");
    private final ModelScales scales = SkyBlockCompanionClient.modelScales();
    private final IntegerSettings<HeldItemOption> heldItems = SkyBlockCompanionClient.heldItemSettings();
    private int playerSizingY;
    private int heldItemY;

    public SettingsScreen(Screen parent) {
        super(parent, Component.translatable("screen.skyblock_companion.settings"));
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(200, width - 20);
        int left = (width - buttonWidth) / 2;
        Target[] targets = Target.values();
        HeldItemOption[] options = HeldItemOption.values();
        int columns = width >= 300 ? 2 : 1;
        int rows = (options.length + columns - 1) / columns;
        int sectionGap = 6;
        int contentHeight = 2 * HEADING_SPACING + (targets.length + rows) * ROW_SPACING + sectionGap;
        playerSizingY = Math.max(27, (height - 43 - contentHeight + 27) / 2);
        heldItemY = playerSizingY + HEADING_SPACING + targets.length * ROW_SPACING + sectionGap;

        int y = playerSizingY + HEADING_SPACING;
        for (Target target : targets) {
            String key = "screen.skyblock_companion.settings.scale." + target.name().toLowerCase(Locale.ROOT);
            addSlider(left, y, buttonWidth, key, target, scales.get(target), value -> scales.set(target, value));
            y += ROW_SPACING;
        }

        int itemWidth = Math.min(200, (width - 20 - COLUMN_GAP * (columns - 1)) / columns);
        int itemLeft = (width - columns * itemWidth - COLUMN_GAP * (columns - 1)) / 2;
        for (int index = 0; index < options.length; index++) {
            HeldItemOption option = options[index];
            String key = "screen.skyblock_companion.held_item." + option.name().toLowerCase(Locale.ROOT);
            int x = itemLeft + index / rows * (itemWidth + COLUMN_GAP);
            y = heldItemY + HEADING_SPACING + index % rows * ROW_SPACING;
            addSlider(x, y, itemWidth, key, option, heldItems.get(option), value -> heldItems.set(option, value));
        }
        addDoneButton(left, buttonWidth);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, PLAYER_SIZING, width / 2, playerSizingY, 0xFFFFFFFF);
        graphics.centeredText(font, HELD_ITEM, width / 2, heldItemY, 0xFFFFFFFF);
    }

    @Override
    protected void saveSettings() throws IOException {
        scales.save();
        heldItems.save();
    }
}
