package dev.vellum.settings;

import dev.vellum.settings.SettingsGlass.GlassButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static dev.vellum.settings.PresetLoadPopupLayout.BUTTON_HEIGHT;
import static dev.vellum.settings.PresetLoadPopupLayout.PADDING;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

final class PresetsScreen extends Screen {
    private static final String KEY = "screen.vellum.settings.";
    private static final int INSET = 12;
    private static final int NAME_TOP = 41;
    private static final int NAME_HEIGHT = 20;
    private static final int NAME_INSET = 6;
    private static final int LIST_TOP = 89;
    private static final int PROMPT_HEIGHT = 92;
    private final SettingsScreen parent;
    private final SettingsPreset preset;
    private final SavedPresets saved;
    private ScreenRectangle frame = ScreenRectangle.empty();
    private int panelWidth;
    private EditBox presetName;
    private AbstractScrollArea pane;
    private double listScroll;
    private String draftName = "";
    private String pastedCode;
    private String pastedName = "";
    private Component status = Component.empty();
    private LoadPopup loadPopup;

    private record LoadPopup(int x, int y, int width, PresetLoadPopupLayout layout, Component title,
                             List<FormattedCharSequence> message, Button load, Button cancel) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + layout.height();
        }
    }

    PresetsScreen(SettingsScreen parent, SettingsPreset preset, SavedPresets saved) {
        super(label("presets"));
        this.parent = parent;
        this.preset = preset;
        this.saved = saved;
    }

    @Override
    protected void init() {
        frame = SettingsGlass.menuFrame(width, height);
        loadPopup = null;
        if (pane != null) {
            listScroll = pane.scrollAmount();
        }
        pane = null;
        if (pastedCode != null) {
            initNamePrompt();
            return;
        }
        panelWidth = Math.max(1, frame.width() - 2 * INSET - 12);
        int half = (panelWidth - 4) / 2;
        int nameTextInset = (NAME_HEIGHT - font.lineHeight) / 2;
        presetName = nameField(frame.left() + INSET + NAME_INSET, frame.top() + NAME_TOP + nameTextInset,
                Math.max(1, panelWidth - 2 * NAME_INSET));
        presetName.setBordered(false);
        presetName.setHeight(NAME_HEIGHT - nameTextInset);
        presetName.setTextColor(SettingsGlass.TEXT);
        presetName.setValue(draftName);
        presetName.setResponder(value -> draftName = value);

        Properties entries = new Properties();
        boolean available = true;
        try {
            entries = saved.read();
        } catch (IOException exception) {
            available = false;
            status = label("presets_read_failed");
        }
        button("save_current_preset", frame.left() + INSET, frame.top() + 65, half, () -> save(draftName, preset.copyCode())).active = available;
        button("paste_preset", frame.left() + INSET + half + 4, frame.top() + 65, half, this::promptForPastedName).active = available;
        button("copy_current_preset", frame.right() - INSET - 94, frame.top() + 8, 94, () -> copy(preset.copyCode()));
        addPresetRows(entries, saved.names(entries), listScroll);
        addRenderableWidget(new GlassButton(frame.right() - INSET - 64, frame.bottom() - 26, 64, 20,
                CommonComponents.GUI_DONE, button -> onClose()));
    }

    private void initNamePrompt() {
        panelWidth = Math.min(256, width - 2 * INSET);
        int left = (width - panelWidth) / 2 + INSET;
        int top = (height - PROMPT_HEIGHT) / 2;
        int fieldWidth = panelWidth - 2 * INSET;
        int half = (fieldWidth - 4) / 2;
        var name = nameField(left, top + 24, fieldWidth);
        name.setValue(pastedName);
        name.setResponder(value -> pastedName = value);
        button("save_pasted_preset", left, top + 49, half, () -> save(pastedName, pastedCode));
        addRenderableWidget(new GlassButton(left + half + 4, top + 49, fieldWidth - half - 4, 20,
                CommonComponents.GUI_CANCEL, button -> onClose()));
        setInitialFocus(name);
    }

    @Override
    protected void setInitialFocus() {
        // The name prompt already focused its field. A second keyboard focus pass would advance to Save.
        if (pastedCode == null) super.setInitialFocus();
    }

    private EditBox nameField(int x, int y, int width) {
        Component nameLabel = label("preset_name");
        var name = addRenderableWidget(new EditBox(font, x, y, width, NAME_HEIGHT, nameLabel) {
            @Override
            public boolean isMouseOver(double mouseX, double mouseY) {
                if (pastedCode != null) return super.isMouseOver(mouseX, mouseY);
                int left = frame.left() + INSET;
                int top = frame.top() + NAME_TOP;
                return isActive() && mouseX >= left && mouseX < left + panelWidth
                        && mouseY >= top && mouseY < top + NAME_HEIGHT;
            }
        });
        name.setMaxLength(40);
        name.setHint(nameLabel);
        return name;
    }

    private void addPresetRows(Properties entries, List<String> names, double previousScroll) {
        var rows = LinearLayout.vertical().spacing(2);
        rows.addChild(presetRow(label("built_in_preset"), SettingsPreset.BUILT_IN_CODE, null));
        for (String presetName : names) {
            rows.addChild(presetRow(Component.literal(presetName), entries.getProperty(presetName),
                    () -> confirmDelete(presetName)));
        }
        var scrollable = new ScrollableLayout(minecraft, rows, Math.max(1, frame.height() - LIST_TOP - 34),
                ScrollableLayout.ReserveStrategy.RIGHT);
        scrollable.arrangeElements();
        scrollable.setX(frame.left() + INSET);
        scrollable.setY(frame.top() + LIST_TOP);
        scrollable.visitWidgets(widget -> pane = (AbstractScrollArea) addRenderableWidget(widget));
        pane.setScrollAmount(previousScroll);
    }

    private FrameLayout presetRow(Component name, String code, Runnable delete) {
        int actionWidth = Math.min(60, panelWidth / 5);
        var actions = LinearLayout.horizontal().spacing(4);
        actions.addChild(new GlassButton(actionWidth, 20, label("load_preset"),
                button -> confirmLoad(button, name, code)));
        actions.addChild(action("copy_saved_preset", actionWidth, () -> copy(code)));
        if (delete != null) {
            actions.addChild(action("delete_preset", actionWidth, delete));
        }
        actions.arrangeElements();
        int nameWidth = Math.max(1, panelWidth - actions.getWidth() - 16);
        var displayName = Component.literal(font.plainSubstrByWidth(name.getString(), nameWidth));
        var title = new StringWidget(displayName.withColor(SliderSettingsScreen.TEXT & 0xFFFFFF), font);
        title.setTooltip(Tooltip.create(name));
        var row = new FrameLayout(0, 0, panelWidth, 26);
        row.addChild(title, cell -> cell.paddingLeft(8).alignHorizontallyLeft().alignVerticallyMiddle());
        row.addChild(actions, cell -> cell.paddingRight(4).alignHorizontallyRight().alignVerticallyMiddle());
        return row;
    }

    private void save(String name, String code) {
        String presetName = name.strip();
        if (presetName.isEmpty()) {
            status = label("preset_name_required");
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
        if (pastedCode == null) {
            draftName = "";
        }
        pastedCode = null;
        pastedName = "";
        status = label("preset_saved");
        rebuildWidgets();
    }

    private void promptForPastedName() {
        String code = minecraft.keyboardHandler.getClipboard().strip();
        if (parse(code) != null) {
            pastedCode = code;
            status = Component.empty();
            rebuildWidgets();
        }
    }

    private void confirmLoad(Button anchor, Component name, String code) {
        Runnable apply = parse(code);
        if (apply == null) {
            return;
        }
        int popupWidth = Math.min(220, width - 2 * PADDING);
        int contentWidth = popupWidth - 2 * PADDING;
        var message = font.split(label("preset_load_confirm"), contentWidth);
        var layout = new PresetLoadPopupLayout(font.lineHeight, message.size());
        int popupHeight = layout.height();
        int anchorY = anchor.getY();
        int leftOfAnchor = anchor.getX() - popupWidth - 4;
        int x = Math.clamp(anchor.getX(), PADDING, width - popupWidth - PADDING);
        int y = anchorY + anchor.getHeight() + 4;
        if (leftOfAnchor >= PADDING) {
            x = leftOfAnchor;
            y = anchorY;
        } else if (y + popupHeight > height - PADDING) {
            y = anchorY - popupHeight - 4;
        }
        y = Math.clamp(y, PADDING, Math.max(PADDING, height - popupHeight - PADDING));
        int buttonY = y + layout.buttonsY();
        int buttonWidth = (contentWidth - 4) / 2;
        var load = new GlassButton(x + PADDING, buttonY, buttonWidth, BUTTON_HEIGHT, label("load_preset"), button -> {
            loadPopup = null;
            apply.run();
            parent.presetApplied();
            onClose();
        });
        var cancel = new GlassButton(x + popupWidth - PADDING - buttonWidth, buttonY, buttonWidth, BUTTON_HEIGHT,
                CommonComponents.GUI_CANCEL, button -> loadPopup = null);
        loadPopup = new LoadPopup(x, y, popupWidth, layout,
                Component.translatable(KEY + "preset_load_title", name), message, load, cancel);
    }

    @Override
    public void setFocused(GuiEventListener child) {
        // A button can rebuild this screen during its click. Vanilla then tries to focus the old button.
        if (child == null || children().contains(child)) {
            super.setFocused(child);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        var popup = loadPopup;
        if (popup == null) {
            return super.mouseClicked(event, doubleClick);
        }
        if (!popup.contains(event.x(), event.y())) {
            loadPopup = null;
        } else if (!popup.load().mouseClicked(event, doubleClick)) {
            popup.cancel().mouseClicked(event, doubleClick);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        return loadPopup != null || super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        var popup = loadPopup;
        if (popup == null) {
            return super.keyPressed(event);
        }
        if (event.isEscape()) {
            loadPopup = null;
        } else if (event.isCycleFocus()) {
            boolean focusLoad = popup.cancel().isFocused() || !popup.load().isFocused() && !event.hasShiftDown();
            popup.load().setFocused(focusLoad);
            popup.cancel().setFocused(!focusLoad);
        } else if (popup.load().isFocused()) {
            popup.load().keyPressed(event);
        } else if (popup.cancel().isFocused()) {
            popup.cancel().keyPressed(event);
        }
        return true;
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

    private void copy(String code) {
        minecraft.keyboardHandler.setClipboard(code);
        status = label("preset_copied");
    }

    private Button button(String key, int x, int y, int width, Runnable action) {
        return addRenderableWidget(new GlassButton(x, y, width, 20, label(key), button -> action.run()));
    }

    private Button action(String key, int width, Runnable action) {
        return new GlassButton(width, 20, label(key), button -> action.run());
    }

    private static Component label(String key) {
        return Component.translatable(KEY + key);
    }

    @Override
    public void onClose() {
        if (pastedCode != null) {
            pastedCode = null;
            pastedName = "";
            status = Component.empty();
            rebuildWidgets();
            return;
        }
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        SettingsGlass.drawScene(minecraft, graphics, width, height);
        if (pastedCode != null) {
            int left = (width - panelWidth) / 2;
            int top = (height - PROMPT_HEIGHT) / 2;
            SettingsGlass.popup(graphics, left, top, left + panelWidth, top + PROMPT_HEIGHT);
        } else {
            SettingsGlass.drawFrame(graphics, frame, 0);
            int left = frame.left() + INSET;
            int nameY = frame.top() + NAME_TOP;
            SettingsGlass.input(graphics, left, nameY, left + panelWidth, nameY + NAME_HEIGHT, presetName.isFocused());
            if (pane != null) {
                SettingsGlass.card(graphics, left, frame.top() + LIST_TOP, left + panelWidth, frame.bottom() - 34);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        var popup = loadPopup;
        super.extractRenderState(graphics, popup == null ? mouseX : -1, popup == null ? mouseY : -1, delta);
        if (pastedCode != null) {
            int top = (height - PROMPT_HEIGHT) / 2;
            graphics.centeredText(font, label("name_pasted_preset").copy().withStyle(ChatFormatting.BOLD),
                    width / 2, top + 10, SliderSettingsScreen.TEXT);
            graphics.centeredText(font, font.plainSubstrByWidth(status.getString(), panelWidth - 2 * INSET),
                    width / 2, top + 76, SliderSettingsScreen.TEXT);
            return;
        }
        graphics.text(font, title.copy().withStyle(ChatFormatting.BOLD), frame.left() + INSET, frame.top() + 15, SliderSettingsScreen.TEXT);
        graphics.text(font, font.plainSubstrByWidth(status.getString(), Math.max(0, frame.width() - 3 * INSET - 64)),
                frame.left() + INSET, frame.bottom() - 19, SliderSettingsScreen.TEXT);
        if (popup != null) {
            graphics.nextStratum();
            int x = popup.x();
            int y = popup.y();
            var layout = popup.layout();
            SettingsGlass.popup(graphics, x, y, x + popup.width(), y + layout.height());
            int textX = x + PADDING;
            graphics.text(font, font.plainSubstrByWidth(popup.title().getString(), popup.width() - 2 * PADDING),
                    textX, y + layout.titleY(), SliderSettingsScreen.TEXT);
            for (int i = 0; i < popup.message().size(); i++) {
                graphics.text(font, popup.message().get(i), textX, y + layout.messageLineY(i), SliderSettingsScreen.TEXT);
            }
            popup.load().extractRenderState(graphics, mouseX, mouseY, delta);
            popup.cancel().extractRenderState(graphics, mouseX, mouseY, delta);
        }
    }
}
