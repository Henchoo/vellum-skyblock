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
    private final ModelScales scales = SkyBlockCompanionClient.modelScales();
    private final IntegerSettings<HeldItemOption> heldItems = SkyBlockCompanionClient.heldItemSettings();

    private final IntegerSettings<ChatCopyOption> chatCopy = SkyBlockCompanionClient.chatCopySettings();

    public SettingsScreen(Screen parent) {
        super(parent, Component.translatable("screen.skyblock_companion.settings"));
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(200, width - 28);
        int left = (width - buttonWidth) / 2;
        LinearLayout options = LinearLayout.vertical().spacing(2);
        options.defaultCellSetting().alignHorizontallyCenter();
        addHeading(options, "screen.skyblock_companion.settings.player_sizing", 0);
        for (Target target : Target.values()) {
            String key = "screen.skyblock_companion.settings.scale." + target.name().toLowerCase(Locale.ROOT);
            options.addChild(sliderRow(buttonWidth, key, target, scales.get(target), value -> scales.set(target, value)));
        }

        addHeading(options, "screen.skyblock_companion.held_item.rotation", 8);
        addHeldItemSliders(options, buttonWidth, HeldItemOption.ROLL, HeldItemOption.YAW, HeldItemOption.PITCH);

        addHeading(options, "screen.skyblock_companion.held_item.size_and_position", 8);
        addHeldItemSliders(options, buttonWidth,
                HeldItemOption.SCALE, HeldItemOption.X, HeldItemOption.Y, HeldItemOption.Z);

        addHeading(options, "screen.skyblock_companion.held_item.swing", 8);
        addHeldItemSliders(options, buttonWidth, HeldItemOption.SWING_SPEED);
        options.addChild(CycleButton.onOffBuilder(heldItems.get(HeldItemOption.IGNORE_HASTE) == 1)
                .create(0, 0, buttonWidth, 20, Component.translatable("screen.skyblock_companion.held_item.ignore_haste"),
                        (button, enabled) -> heldItems.set(HeldItemOption.IGNORE_HASTE, enabled ? 1 : 0)));

        addHeading(options, "screen.skyblock_companion.chat", 8);
        for (ChatCopyOption option : ChatCopyOption.values()) {
            String key = "screen.skyblock_companion.chat." + option.name().toLowerCase(Locale.ROOT);
            if (option == ChatCopyOption.DUPLICATE_DISTANCE) {
                options.addChild(sliderRow(buttonWidth, key, option, chatCopy.get(option),
                        value -> chatCopy.set(option, value)));
                continue;
            }
            var toggle = option == ChatCopyOption.CLOCK_TIME
                    ? CycleButton.booleanBuilder(Component.literal("Clock time"), Component.literal("Time ago"), option.enabled())
                    : CycleButton.onOffBuilder(option.enabled());
            options.addChild(toggle
                    .create(0, 0, buttonWidth, 20, Component.translatable(key),
                            (button, enabled) -> chatCopy.set(option, enabled ? 1 : 0)));
        }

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

    private void addHeading(LinearLayout options, String key, int topPadding) {
        options.addChild(new StringWidget(Component.translatable(key), font),
                settings -> settings.paddingTop(topPadding).paddingBottom(3));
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
