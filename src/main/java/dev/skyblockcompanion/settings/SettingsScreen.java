package dev.skyblockcompanion.settings;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.helditem.HeldItemOption;
import dev.skyblockcompanion.modelscale.ModelScales;
import dev.skyblockcompanion.modelscale.ModelScales.Target;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.Locale;

public final class SettingsScreen extends SliderSettingsScreen {
    private final java.util.List<Runnable> refreshControls = new java.util.ArrayList<>();
    private final ModelScales scales = SkyBlockCompanionClient.modelScales();
    private final IntegerSettings<HeldItemOption> heldItems = SkyBlockCompanionClient.heldItemSettings();

    private final IntegerSettings<ChatCopyOption> chatCopy = SkyBlockCompanionClient.chatCopySettings();

    public SettingsScreen(Screen parent) {
        super(parent, Component.translatable("screen.skyblock_companion.settings"));
    }

    @Override
    protected void init() {
        refreshControls.clear();
        int buttonWidth = Math.min(200, width - 28);
        int left = (width - buttonWidth) / 2;
        LinearLayout options = LinearLayout.vertical().spacing(2);
        options.defaultCellSetting().alignHorizontallyCenter();
        LinearLayout sizing = section(options, "screen.skyblock_companion.settings.player_sizing", ChatCopyOption.PLAYER_SIZING, 0);
        for (Target target : Target.values()) {
            String key = "screen.skyblock_companion.settings.scale." + target.name().toLowerCase(Locale.ROOT);
            sizing.addChild(sliderRow(buttonWidth, key, target, scales.get(target), value -> scales.set(target, value)));
        }

        LinearLayout rotation = section(options, "screen.skyblock_companion.held_item.rotation", ChatCopyOption.ITEM_ROTATION, 8);
        addHeldItemSliders(rotation, buttonWidth, HeldItemOption.ROLL, HeldItemOption.YAW, HeldItemOption.PITCH);

        LinearLayout transform = section(options, "screen.skyblock_companion.held_item.size_and_position", ChatCopyOption.ITEM_TRANSFORM, 8);
        addHeldItemSliders(transform, buttonWidth,
                HeldItemOption.SCALE, HeldItemOption.X, HeldItemOption.Y, HeldItemOption.Z);

        LinearLayout swing = section(options, "screen.skyblock_companion.held_item.swing", ChatCopyOption.ITEM_SWING, 8);
        addHeldItemSliders(swing, buttonWidth, HeldItemOption.SWING_SPEED);
        swing.addChild(CycleButton.onOffBuilder(heldItems.get(HeldItemOption.IGNORE_HASTE) == 1)
                .create(0, 0, buttonWidth, 20, Component.translatable("screen.skyblock_companion.held_item.ignore_haste"),
                        (button, enabled) -> heldItems.set(HeldItemOption.IGNORE_HASTE, enabled ? 1 : 0)));

        LinearLayout chat = section(options, "screen.skyblock_companion.chat", ChatCopyOption.CHAT, 8);
        for (ChatCopyOption option : ChatCopyOption.values()) {
            if (option == ChatCopyOption.PLAYER_SIZING || option == ChatCopyOption.ITEM_ROTATION
                    || option == ChatCopyOption.ITEM_TRANSFORM || option == ChatCopyOption.ITEM_SWING
                    || option == ChatCopyOption.CHAT) continue;
            String key = "screen.skyblock_companion.chat." + option.name().toLowerCase(Locale.ROOT);
            if (option == ChatCopyOption.DUPLICATE_DISTANCE) {
                var slider = chat.addChild(sliderRow(buttonWidth, key, option, chatCopy.get(option),
                        value -> chatCopy.set(option, value)));
                refreshControls.add(() -> slider.visitWidgets(widget -> widget.active = ChatCopyOption.COMPACT_DUPLICATES.enabled()));
                continue;
            }
            var toggle = option == ChatCopyOption.CLOCK_TIME
                    ? CycleButton.booleanBuilder(Component.literal("Clock time"), Component.literal("Time ago"), option.enabled())
                    : CycleButton.onOffBuilder(option.enabled());
            var control = chat.addChild(toggle
                    .create(0, 0, buttonWidth, 20, Component.translatable(key),
                            (button, enabled) -> { chatCopy.set(option, enabled ? 1 : 0); refresh(); }));
            if (option == ChatCopyOption.CLOCK_TIME || option == ChatCopyOption.COPY_TIMESTAMP) {
                refreshControls.add(() -> control.active = ChatCopyOption.CTRL_CLICK_COPY.enabled());
            }
        }

        refresh();
        int contentTop = 27;
        int contentHeight = Math.max(1, height - 45 - contentTop);
        ScrollableLayout scrollable = new ScrollableLayout(minecraft, options, contentHeight);
        scrollable.arrangeElements();
        scrollable.setMaxHeight(contentHeight);
        scrollable.setX((width - scrollable.getWidth()) / 2);
        scrollable.setY(contentTop + (contentHeight - scrollable.getHeight()) / 2);
        scrollable.visitWidgets(this::addRenderableWidget);
        addDoneButton(left, buttonWidth);
    }

    private LinearLayout section(LinearLayout options, String key, ChatCopyOption master, int topPadding) {
        var heading = LinearLayout.horizontal().spacing(6);
        heading.defaultCellSetting().alignVerticallyMiddle();
        heading.addChild(new StringWidget(Component.translatable(key), font));
        heading.addChild(CycleButton.onOffBuilder(master.enabled()).displayOnlyValue()
                .create(0, 0, 36, 20, Component.translatable(key), (button, enabled) -> {
                    chatCopy.set(master, enabled ? 1 : 0);
                    refresh();
                }));
        options.addChild(heading, cell -> cell.paddingTop(topPadding).paddingBottom(3));
        var body = LinearLayout.vertical().spacing(2);
        options.addChild(body);
        refreshControls.add(() -> body.visitWidgets(widget -> widget.active = master.enabled()));
        return body;
    }

    private void refresh() {
        refreshControls.forEach(Runnable::run);
    }

    private void addHeldItemSliders(LinearLayout options, int width, HeldItemOption... group) {
        for (HeldItemOption option : group) {
            String key = "screen.skyblock_companion.held_item." + option.name().toLowerCase(Locale.ROOT);
            options.addChild(sliderRow(width, key, option, heldItems.get(option), value -> heldItems.set(option, value)));
        }
    }

    @Override
    protected void saveSettings() throws IOException {
        scales.save();
        heldItems.save();
        chatCopy.save();
    }
}
