package dev.vellum.settings;

import dev.vellum.client.HeadlessScreenTest;
import dev.vellum.mobtracker.MobTrackerScreen;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

class NewFeaturesScreenTest extends HeadlessScreenTest {
    @Test
    void opensMobTrackerFromSettingsAndReturnsToTheSameScreen() {
        var settings = new SettingsScreen(null);
        settings.init(320, 240);
        click(settings, button(settings, "screen.vellum.settings.mob_tracker"));

        var opened = ArgumentCaptor.forClass(Screen.class);
        verify(client.gui).setScreen(opened.capture());
        var tracker = assertInstanceOf(MobTrackerScreen.class, opened.getValue());
        tracker.onClose();
        verify(client.gui).setScreen(settings);
    }

    @Test
    void opensCurrentReleaseSettingsAndCommandHelpAndReturnsToAllSettings() {
        var screen = new SettingsScreen(null);
        screen.init(650, 400);
        click(screen, button(screen, "screen.vellum.settings.new_features"));

        var labels = labels(screen);
        assertTrue(labels.contains("screen.vellum.settings.slot_locking"));
        assertTrue(labels.contains("screen.vellum.settings.slot_binding"));
        assertTrue(labels.contains("screen.vellum.settings.missing_enchants"));
        assertTrue(labels.contains("screen.vellum.settings.enchantment_upgrades"));
        assertTrue(labels.contains("screen.vellum.settings.enchants_require_shift"));
        assertTrue(labels.contains("screen.vellum.settings.dungeons.arrow_stack_waypoints"));
        assertTrue(labels.contains("screen.vellum.settings.always_night"));
        assertFalse(labels.contains("screen.vellum.settings.player_sizing"));

        assertTrue(labels.contains("screen.vellum.release.keybinds"));
        assertTrue(labels.contains("screen.vellum.release.slayer"));
        assertTrue(labels.contains("screen.vellum.release.fiesta"));
        assertTrue(labels.contains("screen.vellum.release.burrow"));
        assertTrue(labels.contains("screen.vellum.release.slot_unbind"));
        assertTrue(labels.contains("screen.vellum.release.skyblock_level"));

        var search = screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
        search.setValue("fiesta");
        assertTrue(labels(screen).contains("screen.vellum.release.fiesta"));
        assertFalse(labels(screen).contains("screen.vellum.release.slayer"));
        assertFalse(labels(screen).contains("screen.vellum.settings.no_results"));

        click(screen, button(screen, "screen.vellum.settings.all_settings"));
        assertTrue(labels(screen).contains("screen.vellum.settings.player_sizing"));
        assertFalse(labels(screen).contains("screen.vellum.release.fiesta"));
    }

    private static Button button(SettingsScreen screen, String key) {
        return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getMessage().getContents() instanceof TranslatableContents label
                        && label.getKey().equals(key)).findFirst().orElseThrow();
    }

    private static List<String> labels(SettingsScreen screen) {
        var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
        return pane.children().stream().filter(MultiLineTextWidget.class::isInstance)
                .map(MultiLineTextWidget.class::cast).map(widget -> widget.getMessage().getContents())
                .filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .map(TranslatableContents::getKey).toList();
    }
}
