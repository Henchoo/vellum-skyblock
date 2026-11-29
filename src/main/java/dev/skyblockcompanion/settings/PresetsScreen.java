package dev.skyblockcompanion.settings;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

final class PresetsScreen extends Screen {
    private static final String KEY = "screen.skyblock_companion.settings.";
    private static final int INSET = 12;
    private static final int LIST_TOP = 108;
    private final SettingsScreen parent;
    private final SettingsPreset preset;
    private final SavedPresets saved;
    private int panelWidth;
    private AbstractScrollArea pane;
    private String draftName = "";
    private Component status = Component.empty();

    PresetsScreen(SettingsScreen parent, SettingsPreset preset, SavedPresets saved) {
        super(label("presets"));
        this.parent = parent;
        this.preset = preset;
        this.saved = saved;
    }

    @Override
    protected void init() {
        double previousScroll = pane == null ? 0 : pane.scrollAmount();
        pane = null;
        Properties entries = new Properties();
        boolean available = true;
        try {
            entries = saved.read();
        } catch (IOException exception) {
            available = false;
            status = label("presets_read_failed");
        }
        panelWidth = Math.max(1, Math.min(720, width - 2 * INSET - 12));
        int half = (panelWidth - 4) / 2;
        Component nameLabel = label("preset_name");
        var name = addRenderableWidget(new EditBox(font, INSET, 36, panelWidth, 20, nameLabel));
        name.setMaxLength(40);
        name.setHint(nameLabel);
        name.setValue(draftName);
        name.setResponder(value -> draftName = value);

        button("save_current_preset", INSET, 60, half, () -> save(preset.copyCode())).active = available;
        button("save_pasted_preset", INSET + half + 4, 60, half, () -> save(clipboard())).active = available;
        button("copy_current_preset", INSET, 84, half, () -> copy(preset.copyCode()));
        button("paste_preset", INSET + half + 4, 84, half, () -> load(clipboard(), true));
        if (available) {
            addSavedRows(entries, saved.names(entries), previousScroll);
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width - INSET - 64, height - 26, 64, 20).build());
    }

    private void addSavedRows(Properties entries, List<String> names, double previousScroll) {
        var rows = LinearLayout.vertical().spacing(2);
        if (names.isEmpty()) {
            rows.addChild(new StringWidget(label("no_saved_presets").copy().withColor(SliderSettingsScreen.MUTED & 0xFFFFFF),
                    font), cell -> cell.padding(8));
        }
        int actionWidth = Math.min(60, panelWidth / 5);
        int nameWidth = Math.max(1, panelWidth - 3 * actionWidth - 24);
        for (String presetName : names) {
            String code = entries.getProperty(presetName);
            var row = new FrameLayout(0, 0, panelWidth, 26);
            Component fullName = Component.literal(presetName);
            Component displayName = Component.literal(font.plainSubstrByWidth(presetName, nameWidth));
            var title = new StringWidget(displayName.copy().withColor(SliderSettingsScreen.TEXT & 0xFFFFFF), font);
            title.setTooltip(Tooltip.create(fullName));
            row.addChild(title, cell -> cell.paddingLeft(8).alignHorizontallyLeft().alignVerticallyMiddle());
            var actions = LinearLayout.horizontal().spacing(4);
            actions.addChild(action("load_preset", actionWidth, () -> load(code, false)));
            actions.addChild(action("copy_saved_preset", actionWidth, () -> copy(code)));
            actions.addChild(action("delete_preset", actionWidth, () -> confirmDelete(presetName)));
            row.addChild(actions, cell -> cell.paddingRight(4).alignHorizontallyRight().alignVerticallyMiddle());
            rows.addChild(row);
        }
        var scrollable = new ScrollableLayout(minecraft, rows, Math.max(1, height - LIST_TOP - 34),
                ScrollableLayout.ReserveStrategy.RIGHT);
        scrollable.arrangeElements();
        scrollable.setX(INSET);
        scrollable.setY(LIST_TOP);
        scrollable.visitWidgets(widget -> pane = (AbstractScrollArea) addRenderableWidget(widget));
        pane.setScrollAmount(previousScroll);
    }

    private void save(String code) {
        String presetName = draftName.strip();
        if (presetName.isEmpty()) {
            status = label("preset_name_required");
            return;
        }
        if (parse(code) == null) {
            return;
        }
        try {
            if (!saved.add(presetName, code.strip())) {
                status = label("preset_name_used");
                return;
            }
        } catch (IOException exception) {
            status = label("presets_write_failed");
            return;
        }
        draftName = "";
        status = label("preset_saved");
        rebuildWidgets();
    }

    private void load(String code, boolean confirm) {
        Runnable apply = parse(code);
        if (apply == null) {
            return;
        }
        if (confirm) {
            minecraft.gui.setScreen(new ConfirmScreen(accepted -> {
                if (accepted) {
                    applyAndReturn(apply);
                } else {
                    minecraft.gui.setScreen(this);
                }
            }, label("paste_preset"), label("preset_confirm")));
        } else {
            applyAndReturn(apply);
        }
    }

    private void applyAndReturn(Runnable apply) {
        apply.run();
        parent.presetApplied();
        onClose();
    }

    private Runnable parse(String code) {
        try {
            return preset.readCode(code);
        } catch (IllegalArgumentException exception) {
            status = label("preset_invalid");
            return null;
        }
    }

    private void confirmDelete(String presetName) {
        minecraft.gui.setScreen(new ConfirmScreen(accepted -> {
            if (accepted) {
                try {
                    saved.delete(presetName);
                    status = label("preset_deleted");
                } catch (IOException exception) {
                    status = label("presets_write_failed");
                }
            }
            minecraft.gui.setScreen(this);
        }, label("delete_preset"), Component.translatable(KEY + "preset_delete_confirm", presetName)));
    }

    private String clipboard() {
        return minecraft.keyboardHandler.getClipboard();
    }

    private void copy(String code) {
        minecraft.keyboardHandler.setClipboard(code);
        status = label("preset_copied");
    }

    private Button button(String key, int x, int y, int width, Runnable action) {
        return addRenderableWidget(Button.builder(label(key), button -> action.run()).bounds(x, y, width, 20).build());
    }

    private Button action(String key, int width, Runnable action) {
        return Button.builder(label(key), button -> action.run()).size(width, 20).build();
    }

    private static Component label(String key) {
        return Component.translatable(KEY + key);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        SliderSettingsScreen.drawSettingsBackground(graphics, width, height, 0);
        if (pane != null && height - 34 > LIST_TOP) {
            graphics.fill(INSET, LIST_TOP, INSET + panelWidth, height - 34, 0x752A2422);
            graphics.fill(INSET, LIST_TOP, INSET + 2, height - 34, 0xFF634539);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(font, title.copy().withStyle(ChatFormatting.BOLD), INSET, 15, SliderSettingsScreen.TEXT);
        graphics.text(font, font.plainSubstrByWidth(status.getString(), Math.max(0, width - 3 * INSET - 64)),
                INSET, height - 19, SliderSettingsScreen.TEXT);
    }
}
