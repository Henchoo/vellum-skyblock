package dev.skyblockcompanion.settings;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

final class PresetsScreen extends Screen {
    private static final String KEY = "screen.skyblock_companion.settings.";
    private final SettingsScreen parent;
    private final SettingsPreset preset;
    private final SavedPresets saved;
    private int panelTop;
    private String draftName = "";
    private String selected;
    private Component status = Component.empty();

    PresetsScreen(SettingsScreen parent, SettingsPreset preset, SavedPresets saved) {
        super(label("presets"));
        this.parent = parent;
        this.preset = preset;
        this.saved = saved;
    }

    @Override
    protected void init() {
        Properties entries = new Properties();
        boolean available = true;
        try {
            entries = saved.read();
        } catch (IOException exception) {
            available = false;
            status = label("presets_read_failed");
        }
        List<String> names = saved.names(entries);
        if (selected == null || !names.contains(selected)) {
            selected = names.isEmpty() ? null : names.getFirst();
        }
        int panelWidth = Math.min(340, width - 24);
        int left = (width - panelWidth) / 2;
        int y = Math.max(31, (height - 158) / 2);
        panelTop = y;
        Component nameLabel = label("preset_name");
        var name = addRenderableWidget(new EditBox(font, left, y, panelWidth, 20, nameLabel));
        name.setMaxLength(40);
        name.setHint(nameLabel);
        name.setValue(draftName);
        name.setResponder(value -> draftName = value);

        int half = (panelWidth - 4) / 2;
        button("save_current_preset", left, y + 24, half, () -> save(preset.copyCode())).active = available;
        button("save_pasted_preset", left + half + 4, y + 24, half, () -> save(clipboard())).active = available;
        if (names.isEmpty()) {
            button("no_saved_presets", left, y + 53, panelWidth, () -> {}).active = false;
        } else {
            addRenderableWidget(CycleButton.builder(Component::literal, selected).withValues(names)
                    .create(left, y + 53, panelWidth, 20, label("saved_preset"),
                            (button, value) -> selected = value));
        }

        Properties codes = entries;
        int third = (panelWidth - 8) / 3;
        button("load_preset", left, y + 77, third, () -> load(codes.getProperty(selected), false)).active = selected != null;
        button("copy_preset", left + third + 4, y + 77, third, () -> copy(codes.getProperty(selected))).active = selected != null;
        button("delete_preset", left + 2 * (third + 4), y + 77, panelWidth - 2 * (third + 4),
                this::confirmDelete).active = selected != null;
        button("copy_current_preset", left, y + 106, half, () -> copy(preset.copyCode()));
        button("paste_preset", left + half + 4, y + 106, half, () -> load(clipboard(), true));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width - 76, 6, 64, 20).build());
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
        selected = presetName;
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

    private void confirmDelete() {
        String presetName = selected;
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

    private static Component label(String key) {
        return Component.translatable(KEY + key);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, panelTop - 16, SliderSettingsScreen.TEXT);
        graphics.centeredText(font, status, width / 2, panelTop + 132, SliderSettingsScreen.TEXT);
    }
}
