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
    private static final Component PLAYER_SIZING = Component.translatable("screen.skyblock_companion.settings.player_sizing");
    private static final Component HELD_ITEM = Component.translatable("screen.skyblock_companion.held_item");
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
        options.addChild(new StringWidget(PLAYER_SIZING, font), settings -> settings.paddingBottom(3));
        for (Target target : Target.values()) {
            String key = "screen.skyblock_companion.settings.scale." + target.name().toLowerCase(Locale.ROOT);
            options.addChild(sliderRow(buttonWidth, key, target, scales.get(target), value -> scales.set(target, value)));
        }

        options.addChild(new StringWidget(HELD_ITEM, font), settings -> settings.paddingTop(6).paddingBottom(3));
        for (HeldItemOption option : HeldItemOption.values()) {
            String key = "screen.skyblock_companion.held_item." + option.name().toLowerCase(Locale.ROOT);
            if (option == HeldItemOption.IGNORE_HASTE) {
                options.addChild(CycleButton.onOffBuilder(heldItems.get(option) == 1)
                        .create(0, 0, buttonWidth, 20, Component.translatable(key),
                                (button, enabled) -> heldItems.set(option, enabled ? 1 : 0)));
                continue;
            }
            options.addChild(sliderRow(buttonWidth, key, option, heldItems.get(option), value -> heldItems.set(option, value)));
        }
        options.addChild(CycleButton.onOffBuilder(chatCopy.get(ChatCopyOption.CTRL_CLICK_COPY) == 1)
                .create(0, 0, buttonWidth, 20, Component.translatable("screen.skyblock_companion.chat.ctrl_click_copy"),
                        (button, enabled) -> chatCopy.set(ChatCopyOption.CTRL_CLICK_COPY, enabled ? 1 : 0)),
                settings -> settings.paddingTop(6));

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

    @Override
    protected void saveSettings() throws IOException {
        scales.save();
        heldItems.save();
        chatCopy.save();
    }
}
