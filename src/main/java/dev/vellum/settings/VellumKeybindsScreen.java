package dev.vellum.settings;

import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class VellumKeybindsScreen extends KeyBindsScreen {
    private ScreenRectangle frame = ScreenRectangle.empty();
    public VellumKeybindsScreen(Screen parent, Options options) {
        super(parent, options);
    }

    @Override
    public Component getTitle() {
        return Component.translatable("screen.vellum.keybinds");
    }

    @Override
    protected void addTitle() {
        // Draw the title at the shared Settings header position.
    }

    @Override
    protected void repositionElements() {
        super.repositionElements();
        frame = SettingsGlass.menuFrame(width, height);
        int footerY = frame.bottom() - 26;
        for (var child : children()) {
            if (child instanceof KeyBindsList bindings) {
                bindings.updateSizeAndPosition(width, Math.max(1, frame.height() - 75), frame.top() + 41);
            } else if (child instanceof Button button) {
                boolean reset = !button.getMessage().equals(CommonComponents.GUI_DONE);
                if (reset) button.setMessage(Component.translatable("screen.vellum.keybinds.reset"));
                int buttonWidth = reset ? 120 : 64;
                button.setRectangle(buttonWidth, 20,
                        reset ? frame.left() + 12 : frame.right() - 12 - buttonWidth, footerY);
            }
        }
    }

    public int keybindRowWidth() {
        // Vanilla places the scrollbar beyond the right edge of the centered row.
        return Math.max(1, SettingsGlass.menuFrame(width, height).width() - 56);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        return mouseX >= frame.left() + 12 && mouseX < frame.right() - 12
                && super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    public static void drawButtonSprite(GuiGraphicsExtractor graphics, Button button) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SettingsGlass.controlSprite(button, false),
                button.getX(), button.getY(), button.getWidth(), button.getHeight());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.text(font, getTitle().copy().withStyle(ChatFormatting.BOLD),
                frame.left() + 12, frame.top() + 15, SettingsGlass.TEXT);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        SettingsGlass.drawScene(minecraft, graphics, width, height);
        SettingsGlass.drawFrame(graphics, frame, 0);
        SettingsGlass.card(graphics, frame.left() + 12, frame.top() + 41,
                frame.right() - 12, frame.bottom() - 34);
        minecraft.gui.hud.extractDeferredSubtitles();
    }
}
