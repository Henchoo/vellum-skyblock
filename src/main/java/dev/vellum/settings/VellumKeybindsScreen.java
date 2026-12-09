package dev.vellum.settings;

import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

public final class VellumKeybindsScreen extends KeyBindsScreen {
    public VellumKeybindsScreen(Screen parent, Options options) {
        super(parent, options);
    }

    @Override
    public Component getTitle() {
        return Component.translatable("screen.vellum.keybinds");
    }

    @Override
    protected void addTitle() {
        layout.addTitleHeader(getTitle(), font);
    }
}
