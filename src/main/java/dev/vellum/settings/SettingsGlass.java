package dev.vellum.settings;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class SettingsGlass {
    static final int TEXT = 0xFFF9F4ED;
    static final int MUTED = 0xFFDED3CA;
    static final int COPPER = 0xFFFFCDAC;
    static final int FAVORITE_YELLOW = 0xFFFFD85A;
    static final int DIVIDER = 0x26FFF1E6;

    private static final int PANEL_EDGE = 0x58F5DACE;
    private static final int PANEL_TINT = 0xF2332930;
    private static final int OUTER_INSET = 6;
    private static final Identifier BUTTON = sprite("button");
    private static final Identifier HIGHLIGHTED = sprite("button_highlighted");
    private static final Identifier DISABLED = sprite("button_disabled");
    private static final Identifier ON = sprite("button_on");
    private static final Identifier ON_HIGHLIGHTED = sprite("button_on_highlighted");

    private SettingsGlass() {}

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath("vellum", "settings/" + name);
    }

    static Identifier controlSprite(AbstractWidget widget, boolean selected) {
        if (!widget.active) return DISABLED;
        if (selected) return widget.isHoveredOrFocused() ? ON_HIGHLIGHTED : ON;
        return widget.isHoveredOrFocused() ? HIGHLIGHTED : BUTTON;
    }

    static void drawScene(Minecraft client, GuiGraphicsExtractor graphics, int width, int height) {
        if (client.level == null) {
            client.gameRenderer.panorama().extractRenderState(graphics, width, height);
        }
        if (client.options.getMenuBackgroundBlurriness() > 0) {
            graphics.blurBeforeThisStratum();
        }
        graphics.fillGradient(0, 0, width, height, 0x1A241A25, 0x39181420);
    }

    static ScreenRectangle menuFrame(int width, int height) {
        int frameWidth = Math.min(width, Math.max(390, Math.round(width * 0.7f)));
        int frameHeight = Math.min(height, Math.max(252, Math.round(height * 0.7f)));
        return new ScreenRectangle((width - frameWidth) / 2, (height - frameHeight) / 2, frameWidth, frameHeight);
    }

    static void drawFrame(GuiGraphicsExtractor graphics, int width, int height, int sidebarWidth) {
        drawFrame(graphics, new ScreenRectangle(0, 0, width, height), sidebarWidth);
    }

    static void drawFrame(GuiGraphicsExtractor graphics, ScreenRectangle frame, int sidebarWidth) {
        int left = frame.left() + OUTER_INSET;
        int right = frame.right() - OUTER_INSET;
        int top = frame.top();
        int bottom = frame.bottom();
        panel(graphics, left, top + 4, right, top + 32);
        panel(graphics, left, bottom - 30, right, bottom - 3);
        if (sidebarWidth > 0) {
            panel(graphics, left, top + 34, frame.left() + sidebarWidth - 4, bottom - 32);
        }
        int contentLeft = sidebarWidth > 0 ? frame.left() + sidebarWidth + 5 : left;
        panel(graphics, contentLeft, top + 34, right, bottom - 32);
    }

    static void panel(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        surface(graphics, left, top, right, bottom, 8, PANEL_EDGE, PANEL_TINT);
    }

    static void card(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        surface(graphics, left, top, right, bottom, 6, 0x26FFF0EA, 0x314A3740);
    }

    static void popup(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        surface(graphics, left, top, right, bottom, 7, 0x8EF5DACE, 0xF32B222D);
    }

    static void navigation(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom,
                           boolean selected) {
        surface(graphics, left, top, right, bottom, 5,
                selected ? 0x8BFFD4B6 : 0x3CFFF0EA, selected ? 0x67B47561 : 0x40AC8694);
    }

    static void input(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, boolean highlighted) {
        surface(graphics, left, top, right, bottom, 6,
                highlighted ? 0x88FFD4B6 : 0x24FFF3EA, 0x992D2430);
    }

    static void sliderTrack(GuiGraphicsExtractor graphics, int left, int right, int y, int thumb, int accent) {
        roundedRect(graphics, left, y - 1, right, y + 2, 1, 0xAA847280);
        if (thumb > left) graphics.fill(left, y - 1, thumb, y + 2, accent);
        roundedRect(graphics, thumb - 4, y - 3, thumb + 4, y + 5, 4, accent);
    }

    private static void surface(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int radius,
                                int outline, int tint) {
        roundedRect(graphics, left, top, right, bottom, radius, outline);
        roundedRect(graphics, left + 1, top + 1, right - 1, bottom - 1, radius - 1, tint);
    }

    private static void roundedRect(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom,
                                    int radius, int color) {
        if (right <= left || bottom <= top) return;
        int corner = Math.min(radius, Math.min(right - left, bottom - top) / 2);
        if (top + corner < bottom - corner) {
            graphics.fill(left, top + corner, right, bottom - corner, color);
        }
        for (int row = 0; row < corner; row++) {
            double dy = corner - row - 0.5;
            int inset = (int) Math.round(corner - Math.sqrt(corner * corner - dy * dy));
            graphics.fill(left + inset, top + row, right - inset, top + row + 1, color);
            graphics.fill(left + inset, bottom - row - 1, right - inset, bottom - row, color);
        }
    }

    static final class GlassButton extends Button {
        GlassButton(int width, int height, Component label, OnPress action) {
            this(0, 0, width, height, label, action);
        }

        GlassButton(int x, int y, int width, int height, Component label, OnPress action) {
            this(x, y, width, height, label, action, DEFAULT_NARRATION);
        }

        GlassButton(int x, int y, int width, int height, Component label, OnPress action, CreateNarration narration) {
            super(x, y, width, height, label, action, narration);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, controlSprite(this, false),
                    getX(), getY(), getWidth(), getHeight());
            extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
        }
    }
}
