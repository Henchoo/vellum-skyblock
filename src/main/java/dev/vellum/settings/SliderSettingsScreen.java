package dev.vellum.settings;

import dev.vellum.settings.SettingsGlass.GlassButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

abstract class SliderSettingsScreen extends Screen {
    protected static final int TEXT = SettingsGlass.TEXT;
    protected static final int MUTED = SettingsGlass.MUTED;
    protected static final int COPPER = SettingsGlass.COPPER;

    private static final Logger LOGGER = LoggerFactory.getLogger(SliderSettingsScreen.class);
    private static final int AUTOSAVE_DELAY_TICKS = 5;
    private static final int RETRY_DELAY_TICKS = 100;
    private static final int SLIDER_HEIGHT = 30;
    private static final int RESET_GAP = 6;
    private final Screen parent;
    private int ticksUntilSave;
    private boolean saveFailed;

    SliderSettingsScreen(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    protected final LinearLayout sliderControls(int width, Component label, String unit,
                                                IntegerSettings.Option option, IntSupplier read, IntConsumer update,
                                                Consumer<Runnable> registerRefresh) {
        Component resetLabel = Component.translatable("screen.vellum.settings.reset");
        int resetWidth = Math.min(width / 2, font.width(resetLabel) + 10);
        LinearLayout row = LinearLayout.horizontal().spacing(RESET_GAP);
        row.defaultCellSetting().alignVerticallyMiddle();
        SettingSlider slider = row.addChild(new SettingSlider(width - resetWidth - RESET_GAP, label, unit, option,
                read.getAsInt(), update));
        registerRefresh.accept(() -> slider.syncValue(read.getAsInt()));
        row.addChild(new GlassButton(resetWidth, AbstractSliderButton.DEFAULT_HEIGHT, resetLabel,
                button -> slider.reset()));
        return row;
    }

    protected final void queueAutosave() {
        if (ticksUntilSave == 0 || (saveFailed && ticksUntilSave > AUTOSAVE_DELAY_TICKS)) {
            ticksUntilSave = AUTOSAVE_DELAY_TICKS;
        }
    }

    @Override
    public void tick() {
        if (ticksUntilSave > 0 && --ticksUntilSave == 0) {
            save();
        }
    }

    @Override
    public final void onClose() {
        if (flush()) {
            minecraft.gui.setScreen(parent);
        }
    }

    @Override
    public void removed() {
        flush();
    }

    protected final boolean hasSaveFailure() {
        return saveFailed;
    }

    private boolean flush() {
        return ticksUntilSave == 0 || save();
    }

    private boolean save() {
        try {
            saveSettings();
            ticksUntilSave = 0;
            saveFailed = false;
            return true;
        } catch (IOException exception) {
            if (!saveFailed) {
                LOGGER.warn("Could not save settings for {}", title.getString(), exception);
            }
            ticksUntilSave = RETRY_DELAY_TICKS;
            saveFailed = true;
            return false;
        }
    }

    protected abstract void saveSettings() throws IOException;

    private final class SettingSlider extends AbstractSliderButton {
        private final Component label;
        private final String unit;
        private final IntegerSettings.Option option;
        private final IntConsumer update;
        private int appliedValue;

        private SettingSlider(int width, Component label, String unit, IntegerSettings.Option option,
                              int initialValue, IntConsumer update) {
            super(0, 0, width, SLIDER_HEIGHT, Component.empty(), fraction(option, initialValue));
            this.label = label;
            this.unit = unit;
            this.option = option;
            this.update = update;
            appliedValue = initialValue;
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

        private void syncValue(int current) {
            if (current != appliedValue) {
                appliedValue = current;
                setValue(fraction(option, current));
            }
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.vellum.settings.slider_value",
                    label, currentValue() + unit));
        }

        @Override
        protected void applyValue() {
            int current = currentValue();
            if (current != appliedValue) {
                appliedValue = current;
                update.accept(current);
                queueAutosave();
            }
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            int left = getX() + HANDLE_WIDTH / 2;
            int right = getX() + getWidth() - HANDLE_WIDTH / 2;
            int y = getY() + 21;
            int thumb = left + (int) Math.round(value * (right - left));
            int accent = active ? COPPER : 0xFF786C63;
            if (active && isHoveredOrFocused()) {
                SettingsGlass.input(graphics, getX(), getY(), getRight(), getBottom(), isFocused());
            }
            graphics.text(font, currentValue() + unit, left, getY() + 5, active ? TEXT : MUTED);
            SettingsGlass.sliderTrack(graphics, left, right, y, thumb, accent);
            handleCursor(graphics);
        }
    }
}
