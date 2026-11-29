package dev.skyblockcompanion.settings;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.function.IntConsumer;

abstract class SliderSettingsScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger(SliderSettingsScreen.class);
    private final Screen parent;
    private boolean saveFailed;

    SliderSettingsScreen(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    protected final LinearLayout sliderRow(int width, String key, IntegerSettings.Option option,
                                   int initialValue, IntConsumer update) {
        Component resetLabel = Component.translatable("screen.skyblock_companion.settings.reset");
        int resetWidth = font.width(resetLabel) + 16;
        int sliderWidth = width - resetWidth - 4;
        LinearLayout row = LinearLayout.horizontal().spacing(4);
        SettingSlider slider = row.addChild(new SettingSlider(0, 0, sliderWidth, key, option,
                initialValue, update));
        row.addChild(Button.builder(resetLabel, button -> slider.reset())
                .size(resetWidth, AbstractSliderButton.DEFAULT_HEIGHT)
                .build());
        return row;
    }

    protected final void addDoneButton(int x, int width) {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x, height - 30, width, 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        if (saveFailed) {
            graphics.centeredText(font, Component.translatable("screen.skyblock_companion.settings.save_failed"),
                    width / 2, height - 43, 0xFFFF6666);
        }
    }

    @Override
    public final void onClose() {
        if (save()) {
            minecraft.gui.setScreen(parent);
        }
    }

    protected final boolean save() {
        try {
            saveSettings();
            saveFailed = false;
            return true;
        } catch (IOException exception) {
            LOGGER.warn("Could not save settings for {}", title.getString(), exception);
            saveFailed = true;
            return false;
        }
    }

    protected abstract void saveSettings() throws IOException;

    private static final class SettingSlider extends AbstractSliderButton {
        private final String key;
        private final IntegerSettings.Option option;
        private final IntConsumer update;

        private SettingSlider(int x, int y, int width, String key, IntegerSettings.Option option,
                              int initialValue, IntConsumer update) {
            super(x, y, width, DEFAULT_HEIGHT, Component.empty(), fraction(option, initialValue));
            this.key = key;
            this.option = option;
            this.update = update;
            updateMessage();
        }

        private static double fraction(IntegerSettings.Option option, int value) {
            return (value - option.min()) / (double) (option.max() - option.min());
        }

        private int currentValue() {
            return (int) Math.round(option.min() + value * (option.max() - option.min()));
        }

        private void reset() {
            setValue(fraction(option, option.defaultValue()));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(key, currentValue()));
        }

        @Override
        protected void applyValue() {
            update.accept(currentValue());
        }
    }
}
