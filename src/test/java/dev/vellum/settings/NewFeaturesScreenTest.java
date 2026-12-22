package dev.vellum.settings;

import dev.vellum.client.HeadlessScreenTest;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.vellum.settings.SettingsScreenTestSupport.button;
import static dev.vellum.settings.SettingsScreenTestSupport.contentPane;
import static org.junit.jupiter.api.Assertions.*;

class NewFeaturesScreenTest extends HeadlessScreenTest {
    @Test
    void settingsOmitsMobTracker() {
        var settings = new SettingsScreen(null);
        settings.init(320, 240);
        assertFalse(settings.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .anyMatch(button -> button.getMessage().getContents() instanceof TranslatableContents label
                        && label.getKey().equals("screen.vellum.settings.mob_tracker")));
    }

    @Test
    void leavesSpaceBelowTheHeaderWhenPlayerSizingIsTheFirstResult() {
        var screen = new SettingsScreen(null);
        screen.init(650, 400);
        var search = screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
        search.setValue("player_sizing");

        var pane = contentPane(screen);
        var presets = button(screen, "screen.vellum.settings.presets");
        assertEquals("screen.vellum.settings.player_sizing", labels(screen).getFirst());
        assertTrue(pane.getY() - presets.getBottom() >= 13, "Space below the Presets button");
    }

    @Test
    void opensCurrentReleaseHighlightsAndReturnsToAllSettings() {
        var screen = new SettingsScreen(null);
        screen.init(650, 400);
        click(screen, button(screen, "screen.vellum.settings.new_features"));

        var labels = labels(screen);
        assertFalse(labels.contains("screen.vellum.chat.copy_single_line"));
        assertFalse(labels.contains("screen.vellum.settings.slot_locking"));
        assertFalse(labels.contains("screen.vellum.settings.player_sizing"));

        assertFalse(labels.contains("screen.vellum.release.slayer_stack_units"));
        assertTrue(labels.contains("screen.vellum.release.settings_glass"));
        assertTrue(labels.contains("screen.vellum.release.settings_groups"));
        assertTrue(labels.contains("screen.vellum.release.settings_favorites"));
        assertEquals(3, bulletCount(screen));
        assertFalse(labels.contains("screen.vellum.release.party_rejoin"));
        assertFalse(labels.contains("screen.vellum.release.slayer_drop_rates"));
        assertFalse(labels.contains("screen.vellum.release.slayer_since"));
        assertFalse(labels.contains("screen.vellum.release.forge_background"));
        assertFalse(labels.contains("screen.vellum.release.kat_upgrades"));
        assertFalse(labels.contains("screen.vellum.release.cocoon_drops"));

        var search = screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
        search.setValue("favorites");
        assertTrue(labels(screen).contains("screen.vellum.release.settings_favorites"));
        assertEquals(1, bulletCount(screen));
        assertFalse(labels(screen).contains("screen.vellum.release.party_sleep"));
        assertFalse(labels(screen).contains("screen.vellum.settings.no_results"));

        click(screen, button(screen, "screen.vellum.settings.all_settings"));
        assertEquals("favorites", search.getValue());
        assertFalse(labels(screen).contains("screen.vellum.settings.player_sizing"));
        search.setValue("");
        assertTrue(labels(screen).contains("screen.vellum.settings.player_sizing"));
        assertFalse(labels(screen).contains("screen.vellum.release.party_sleep"));
        assertEquals(0, bulletCount(screen));
    }

    @Test
    void settingsOmitsSlayerGroundItemControls() {
        var screen = new SettingsScreen(null);
        screen.init(650, 400);
        var search = screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
        search.setValue("slayer_ground_item");
        assertTrue(labels(screen).contains("screen.vellum.settings.no_results"));
    }

    private static List<String> labels(SettingsScreen screen) {
        var pane = contentPane(screen);
        return pane.children().stream().filter(MultiLineTextWidget.class::isInstance)
                .map(MultiLineTextWidget.class::cast).map(widget -> widget.getMessage().getContents())
                .filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .map(TranslatableContents::getKey).toList();
    }

    private static long bulletCount(SettingsScreen screen) {
        return contentPane(screen).children().stream().filter(MultiLineTextWidget.class::isInstance)
                .map(MultiLineTextWidget.class::cast).filter(widget -> widget.getMessage().getString().equals("•"))
                .count();
    }
}
