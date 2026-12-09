package dev.celestia.settings;

import dev.celestia.client.HeadlessScreenTest;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NewFeaturesScreenTest extends HeadlessScreenTest {
    @Test
    void settingsOmitsMobTracker() {
        var settings = new SettingsScreen(null);
        settings.init(320, 240);
        assertFalse(settings.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .anyMatch(button -> button.getMessage().getContents() instanceof TranslatableContents label
                        && label.getKey().equals("screen.celestia.settings.mob_tracker")));
    }

    @Test
    void opensCurrentReleaseHighlightsAndReturnsToAllSettings() {
        var screen = new SettingsScreen(null);
        screen.init(650, 400);
        click(screen, button(screen, "screen.celestia.settings.new_features"));

        var labels = labels(screen);
        assertFalse(labels.contains("screen.celestia.chat.copy_single_line"));
        assertFalse(labels.contains("screen.celestia.settings.slot_locking"));
        assertFalse(labels.contains("screen.celestia.settings.player_sizing"));

        assertTrue(labels.contains("screen.celestia.release.forge_background"));
        assertTrue(labels.contains("screen.celestia.release.rename"));
        assertFalse(labels.contains("screen.celestia.release.kat_upgrades"));
        assertFalse(labels.contains("screen.celestia.release.cocoon_drops"));

        var search = screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
        search.setValue("forge_background");
        assertTrue(labels(screen).contains("screen.celestia.release.forge_background"));
        assertFalse(labels(screen).contains("screen.celestia.settings.no_results"));

        click(screen, button(screen, "screen.celestia.settings.all_settings"));
        assertTrue(labels(screen).contains("screen.celestia.settings.player_sizing"));
        assertFalse(labels(screen).contains("screen.celestia.release.forge_background"));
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
