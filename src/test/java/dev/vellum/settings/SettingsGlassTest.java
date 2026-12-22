package dev.vellum.settings;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vellum.client.HeadlessScreenTest;
import dev.vellum.client.VellumClient;
import dev.vellum.modelscale.ModelScales.Target;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Panorama;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static dev.vellum.settings.SettingsScreenTestSupport.button;
import static dev.vellum.settings.SettingsScreenTestSupport.contentPane;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SettingsGlassTest extends HeadlessScreenTest {
    @Test
    void centersTheSettingsWindowAndItsWidgetsAtDesktopSize() {
        var settings = new SettingsScreen(null);
        settings.init(960, 540);

        assertEquals(new ScreenRectangle(144, 81, 672, 378), SettingsGlass.menuFrame(960, 540));
        var search = settings.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
        assertTrue(search.getX() > 156);
        assertTrue(search.getY() >= 123);
        assertFalse(search.isBordered());
        assertTrue(settings.mouseClicked(mouse(search.getX() - 2, search.getY() - 2,
                InputConstants.MOUSE_BUTTON_LEFT), false));
        assertTrue(search.isFocused());
        assertEquals(804, button(settings, "gui.done").getRight());
    }

    @Test
    void keepsEveryCategoryAboveTheFooterAtCompactSize() {
        var settings = new SettingsScreen(null);
        settings.init(320, 240);

        assertEquals(new ScreenRectangle(0, 0, 320, 240), SettingsGlass.menuFrame(320, 240));
        var sidebar = settings.children().stream().filter(AbstractContainerWidget.class::isInstance)
                .map(AbstractContainerWidget.class::cast)
                .filter(container -> container.children().stream().anyMatch(child ->
                        child instanceof Button button && hasLabel(button, "screen.vellum.settings.always_night")))
                .findFirst().orElseThrow();
        var newFeatures = button(settings, "screen.vellum.settings.new_features");
        var favorites = button(settings, "screen.vellum.settings.favorites");
        assertTrue(newFeatures.getHeight() >= 16);
        assertTrue(favorites.getY() - newFeatures.getBottom() >= 2);
        var content = contentPane(settings);
        assertTrue(settings.children().indexOf(sidebar) < settings.children().indexOf(content));
        var scrollArea = (AbstractScrollArea) sidebar;
        assertTrue(scrollArea.maxScrollAmount() > 0);
        scrollArea.setScrollAmount(scrollArea.maxScrollAmount());
        click(settings, button(settings, "screen.vellum.settings.skyblock"));
        drawSettings(settings);
        scrollArea.setScrollAmount(scrollArea.maxScrollAmount());

        var last = sidebar.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .toList().getLast();
        assertTrue(hasLabel(last, "screen.vellum.settings.dungeons")
                || hasLabel(last, "screen.vellum.settings.dungeon_extras"));
        assertTrue(last.getHeight() >= 10);
        assertTrue(last.getBottom() <= button(settings, "gui.done").getY());

        click(settings, last);

        assertTrue(content.scrollAmount() > 0);
        var title = content.children().stream().filter(MultiLineTextWidget.class::isInstance)
                .map(MultiLineTextWidget.class::cast).filter(widget -> widget.getMessage().getString()
                        .equals(last.getMessage().getString())).findFirst().orElseThrow();
        assertTrue(title.getY() >= content.getY() && title.getY() < content.getY() + 24);
    }

    @Test
    void opensOnlyTheCurrentSidebarGroup() {
        var settings = new SettingsScreen(null);
        settings.init(650, 400);
        var first = button(settings, "screen.vellum.settings.player_sizing");
        var sidebar = settings.children().stream().filter(AbstractContainerWidget.class::isInstance)
                .map(AbstractContainerWidget.class::cast).filter(container -> container.children().contains(first))
                .findFirst().orElseThrow();
        var headings = List.of("appearance", "held_item", "communication", "inventory", "skyblock").stream()
                .map(label -> button(settings, "screen.vellum.settings." + label)).toList();
        var navigation = List.copyOf(sidebar.children());
        for (int index = 1; index < headings.size(); index++) {
            assertTrue(navigation.indexOf(headings.get(index - 1)) < navigation.indexOf(headings.get(index)));
        }
        assertTrue(first.getX() > headings.getFirst().getX());
        assertEquals(navigation.indexOf(headings.getFirst()) + 1, navigation.indexOf(first));
        assertFalse(navigation.stream().anyMatch(child -> child instanceof Button link
                && hasLabel(link, "screen.vellum.held_item.rotation")));

        click(settings, headings.get(1));
        drawSettings(settings);
        var content = (AbstractScrollArea) contentPane(settings);
        double rotationStart = content.scrollAmount();
        assertTrue(rotationStart > content.getHeight() / 2);
        assertFalse(sidebar.children().contains(first));
        assertTrue(sidebar.children().contains(button(settings, "screen.vellum.held_item.rotation")));

        double rotationAtCenter = rotationStart - content.getHeight() / 2;
        content.setScrollAmount(rotationAtCenter - 1);
        drawSettings(settings);
        assertTrue(sidebar.children().contains(first));

        content.setScrollAmount(rotationAtCenter + 1);
        drawSettings(settings);
        assertFalse(sidebar.children().contains(first));
        assertTrue(sidebar.children().contains(button(settings, "screen.vellum.held_item.rotation")));

        settings.mouseScrolled(content.getX() + 1, content.getY() + 1, 0, 1000);
        drawSettings(settings);
        assertTrue(sidebar.children().contains(first));
        assertFalse(sidebar.children().stream().anyMatch(child -> child instanceof Button link
                && hasLabel(link, "screen.vellum.held_item.rotation")));
    }

    @Test
    void filtersSidebarAndKeepsSearchWhenNavigating() {
        var settings = new SettingsScreen(null);
        settings.init(650, 400);
        var appearance = button(settings, "screen.vellum.settings.appearance");
        var inventory = button(settings, "screen.vellum.settings.inventory");
        var favorites = button(settings, "screen.vellum.settings.favorites");
        var sidebar = settings.children().stream().filter(AbstractContainerWidget.class::isInstance)
                .map(AbstractContainerWidget.class::cast).filter(container -> container.children().contains(inventory))
                .findFirst().orElseThrow();
        var search = settings.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();

        search.setValue("inventory");
        var labels = contentPane(settings).children().stream().filter(MultiLineTextWidget.class::isInstance)
                .map(MultiLineTextWidget.class::cast).map(widget -> widget.getMessage().getString()).toList();
        assertTrue(labels.contains("screen.vellum.settings.slot_locking"));
        assertTrue(labels.contains("screen.vellum.settings.slot_binding"));
        assertFalse(sidebar.children().contains(appearance));
        assertFalse(sidebar.children().contains(favorites));

        search.setValue("slot_binding");
        assertFalse(sidebar.children().stream().anyMatch(child -> child instanceof Button link
                && hasLabel(link, "screen.vellum.settings.slot_locking")));
        assertTrue(clickSidebarLink(settings, inventory));
        assertEquals("slot_binding", search.getValue());

        search.setValue("slot");
        var binding = button(settings, "screen.vellum.settings.slot_binding");
        assertTrue(clickSidebarLink(settings, binding));
        assertTrue(contentPane(settings).scrollAmount() > 0);
        assertEquals("slot", search.getValue());

        search.setValue("size");
        var transform = button(settings, "screen.vellum.held_item.size_and_position");
        assertTrue(sidebar.children().contains(transform));
        assertTrue(transform.getY() > button(settings, "screen.vellum.settings.held_item").getY());
        assertTrue(clickSidebarLink(settings, transform));
        drawSettings(settings);
        assertTrue(sidebar.children().contains(transform));
        assertEquals("size", search.getValue());

        search.setValue("no such setting");
        assertFalse(sidebar.children().contains(inventory));
        search.setValue("");
        assertTrue(sidebar.children().contains(appearance));
        assertTrue(sidebar.children().contains(inventory));
        assertTrue(sidebar.children().contains(favorites));
    }

    private static boolean clickSidebarLink(SettingsScreen settings, Button link) {
        return settings.mouseClicked(mouse(link.getX() + 1, link.getY() + 1, InputConstants.MOUSE_BUTTON_LEFT), false);
    }

    private static void drawSettings(SettingsScreen settings) {
        settings.extractRenderState(mock(GuiGraphicsExtractor.class, RETURNS_DEEP_STUBS), -1, -1, 0);
    }

    @Test
    void separatesTheSliderValueFromTheThumbAndKeepsResetCentered() {
        var current = new AtomicInteger(19);
        var screen = new SliderSettingsScreen(null, Component.empty()) {
            @Override
            protected void init() {
                LinearLayout controls = sliderControls(120, Component.literal("Scale"), "%", Target.SELF,
                        current::get, current::set, refresh -> {});
                controls.arrangeElements();
                controls.visitWidgets(this::addRenderableWidget);
            }

            @Override
            protected void saveSettings() {}
        };
        screen.init(320, 240);
        var slider = (AbstractSliderButton) screen.children().getFirst();
        var reset = (Button) screen.children().get(1);

        assertTrue(slider.getHeight() >= 28);
        assertTrue(reset.getY() > slider.getY());
        var graphics = mock(GuiGraphicsExtractor.class);
        slider.extractRenderState(graphics, -1, -1, 0);
        verify(graphics).text(client.font, "19%", slider.getX() + 4, slider.getY() + 5, SettingsGlass.TEXT);

        screen.mouseClicked(mouse(slider.getRight() - 4, slider.getY() + 21, InputConstants.MOUSE_BUTTON_LEFT), false);
        assertEquals(Target.SELF.max(), current.get());
        click(screen, reset);
        assertEquals(Target.SELF.defaultValue(), current.get());
    }

    @Test
    void scrollsAnOverlongSidebarShortcutLabel() {
        var settings = new SettingsScreen(null);
        settings.init(320, 240);
        var shortcut = button(settings, "screen.vellum.settings.new_features");
        var graphics = mock(GuiGraphicsExtractor.class);
        var text = mock(ActiveTextCollector.class);
        when(client.font.width(shortcut.getMessage())).thenReturn(shortcut.getWidth());
        when(graphics.textRendererForWidget(shortcut, GuiGraphicsExtractor.HoveredTextEffects.NONE)).thenReturn(text);

        shortcut.extractRenderState(graphics, -1, -1, 0);

        assertTrue(shortcut.getMessage().getStyle().isBold());
        verify(graphics, atLeastOnce()).fill(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        verify(text).acceptScrollingWithDefaultCenter(shortcut.getMessage().copy().withColor(SettingsGlass.TEXT),
                shortcut.getX() + 6, shortcut.getRight() - 6, shortcut.getY(), shortcut.getBottom());
    }

    @Test
    void highlightsFavoritesUntilTheLastStarIsRemoved() {
        var favorites = VellumClient.settingFavorites();
        var saved = favorites.snapshot();
        favorites.replace(Set.of());
        try {
            var settings = new SettingsScreen(null);
            settings.init(650, 400);
            when(client.gui.screen()).thenReturn(settings);
            doAnswer(invocation -> {
                invocation.<Runnable>getArgument(0).run();
                return null;
            }).when(client).schedule(any(Runnable.class));

            var shortcut = button(settings, "screen.vellum.settings.favorites");
            assertTrue(shortcut.getMessage().getStyle().isBold());
            assertFalse(shortcut.isActive());
            var emptyStar = stars(settings, "☆").getFirst();
            assertEquals(Component.literal("☆"), emptyStar.getMessage());
            int originalY = emptyStar.getY();

            click(settings, emptyStar);

            var filledStars = stars(settings, "★");
            assertEquals(2, filledStars.size());
            assertEquals(originalY, filledStars.getLast().getY());
            for (var star : filledStars) {
                assertEquals(Component.literal("★").withColor(SettingsGlass.FAVORITE_YELLOW), star.getMessage());
            }
            assertTrue(shortcut.isActive());
            var graphics = mock(GuiGraphicsExtractor.class);
            shortcut.extractRenderState(graphics, -1, -1, 0);
            verify(graphics).text(eq(client.font), eq(shortcut.getMessage()), anyInt(), anyInt(),
                    eq(SettingsGlass.FAVORITE_YELLOW));

            click(settings, filledStars.getLast());
            assertEquals(originalY, stars(settings, "☆").getFirst().getY());
            assertTrue(stars(settings, "★").isEmpty());
            assertFalse(shortcut.isActive());

            click(settings, stars(settings, "☆").getFirst());
            click(settings, shortcut);
            assertEquals(0, contentPane(settings).scrollAmount());
            click(settings, stars(settings, "★").getFirst());
            assertEquals(0, contentPane(settings).scrollAmount());
            assertTrue(stars(settings, "★").isEmpty());
        } finally {
            favorites.replace(saved);
        }
    }

    private static List<Button> stars(SettingsScreen settings, String glyph) {
        return contentPane(settings).children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getMessage().getString().equals(glyph)).toList();
    }

    @Test
    void drawsTitlePanoramaAndBlursBeforeTheTint() throws ReflectiveOperationException {
        var renderer = mock(GameRenderer.class);
        var panorama = mock(Panorama.class);
        var graphics = mock(GuiGraphicsExtractor.class);
        field(Minecraft.class, client, "gameRenderer", renderer);
        when(renderer.panorama()).thenReturn(panorama);
        when(client.options.getMenuBackgroundBlurriness()).thenReturn(5);

        var settings = new SettingsScreen(null);
        settings.init(650, 400);
        settings.extractBackground(graphics, 0, 0, 0);

        var order = inOrder(panorama, graphics);
        order.verify(panorama).extractRenderState(graphics, 650, 400);
        order.verify(graphics).blurBeforeThisStratum();
        order.verify(graphics).fillGradient(eq(0), eq(0), eq(650), eq(400), anyInt(), anyInt());
    }

    @Test
    void keepsTheWorldVisibleWithMenuBlurDisabled() throws ReflectiveOperationException {
        var renderer = mock(GameRenderer.class);
        var graphics = mock(GuiGraphicsExtractor.class);
        field(Minecraft.class, client, "gameRenderer", renderer);
        field(Minecraft.class, client, "level", mock(ClientLevel.class));
        when(client.options.getMenuBackgroundBlurriness()).thenReturn(0);

        SettingsGlass.drawScene(client, graphics, 320, 240);

        verify(renderer, never()).panorama();
        verify(graphics, never()).blurBeforeThisStratum();
        verify(graphics).fillGradient(eq(0), eq(0), eq(320), eq(240), anyInt(), anyInt());
    }

    @Test
    void keyBindsKeepsVanillaSoundSubtitles() throws ReflectiveOperationException {
        field(Minecraft.class, client, "level", mock(ClientLevel.class));
        var screen = new VellumKeybindsScreen(null, client.options);
        screen.extractBackground(mock(GuiGraphicsExtractor.class), 0, 0, 0);

        verify(client.gui.hud).extractDeferredSubtitles();
    }

    @Test
    void selectionFollowsTheContentAfterJumpingToAnotherCategory() {
        var settings = new SettingsScreen(null);
        settings.init(650, 400);
        click(settings, button(settings, "screen.vellum.settings.communication"));
        drawSettings(settings);
        var chat = button(settings, "screen.vellum.chat");

        var graphics = mock(GuiGraphicsExtractor.class);
        chat.extractRenderState(graphics, -1, -1, 0);

        verify(graphics).text(eq(client.font), eq(chat.getMessage()),
                anyInt(), anyInt(), eq(SettingsGlass.COPPER));
    }

    private static boolean hasLabel(Button button, String label) {
        return button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(label);
    }
}
