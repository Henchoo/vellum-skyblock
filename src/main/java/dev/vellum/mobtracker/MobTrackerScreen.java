package dev.vellum.mobtracker;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MobTrackerScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger(MobTrackerScreen.class);
    private static final String KEY = "screen.vellum.mob_tracker.";
    private final Screen parent;
    private final MobTrackerSettings settings;
    private String query = "";
    private boolean saveFailed;
    private MobList list;

    public MobTrackerScreen(Screen parent, MobTrackerSettings settings) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
        this.settings = settings;
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(320, width - 16);
        int left = (width - contentWidth) / 2;
        var searchLabel = Component.translatable(KEY + "search");
        var search = addRenderableWidget(new EditBox(font, left, 25, contentWidth, 20, searchLabel));
        search.setHint(searchLabel);
        search.setValue(query);
        addRenderableWidget(new RangeSlider(left, contentWidth));
        list = addRenderableWidget(new MobList(left, contentWidth, Math.max(0, height - 124)));
        list.filter(query);
        search.setResponder(value -> {
            query = value;
            list.filter(value);
        });
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 55, height - 25, 110, 20).build());
        setInitialFocus(search);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable(KEY + "selected", settings.selectionCount()),
                width / 2, height - 39, 0xFFE1A17D);
        if (list.children().isEmpty()) {
            graphics.centeredText(font, Component.translatable(KEY + "empty"), width / 2, 84, 0xFFDFCEBE);
        }
        if (saveFailed) {
            graphics.centeredText(font, Component.translatable(KEY + "save_failed"), width / 2, 71, 0xFFFF9999);
        }
    }

    @Override
    public void onClose() {
        if (save()) minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        save();
    }

    private boolean save() {
        try {
            settings.save();
            saveFailed = false;
        } catch (IOException exception) {
            if (!saveFailed) LOGGER.warn("Could not save mob tracker settings", exception);
            saveFailed = true;
        }
        return !saveFailed;
    }

    private final class RangeSlider extends AbstractSliderButton {
        RangeSlider(int left, int width) {
            super(left, 49, width, 20, Component.empty(),
                    (settings.range() - MobTrackerSettings.MIN_RANGE)
                            / (double) (MobTrackerSettings.MAX_RANGE - MobTrackerSettings.MIN_RANGE));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(KEY + "range", settings.range()));
        }

        @Override
        protected void applyValue() {
            settings.setRange(MobTrackerSettings.MIN_RANGE + (int) Math.round(
                    value * (MobTrackerSettings.MAX_RANGE - MobTrackerSettings.MIN_RANGE)));
        }
    }

    private final class MobList extends ContainerObjectSelectionList<MobRow> {
        MobList(int left, int contentWidth, int listHeight) {
            super(MobTrackerScreen.this.minecraft, contentWidth, listHeight, 81, 22);
            updateSizeAndPosition(contentWidth, listHeight, left, 81);
        }

        void filter(String search) {
            setFocused(null);
            clearEntries();
            for (var entry : MobTrackerCatalog.search(search)) addEntry(new MobRow(entry));
            setScrollAmount(0);
        }

        @Override
        public int getRowWidth() {
            return getWidth() - 18;
        }
    }

    private final class MobRow extends ContainerObjectSelectionList.Entry<MobRow> {
        private final Checkbox checkbox;

        MobRow(MobTrackerCatalog.Entry entry) {
            checkbox = Checkbox.builder(Component.literal(entry.name()), font)
                    .maxWidth(list.getRowWidth())
                    .selected(settings.isTracked(entry.key()))
                    .onValueChange((widget, checked) -> settings.setTracked(entry.key(), checked)).build();
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            checkbox.setPosition(getContentX(), getContentY());
            checkbox.extractRenderState(graphics, mouseX, mouseY, delta);
        }

        @Override
        public List<Checkbox> children() {
            return List.of(checkbox);
        }

        @Override
        public List<Checkbox> narratables() {
            return children();
        }
    }
}
