package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.client.HeadlessScreenTest;
import dev.vellum.client.VellumClient;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeatureControlsTest extends HeadlessScreenTest {
    @Test
    void partyMasterSwitchDisablesRepliesAndPreservesIndividualChoices() {
        var settings = VellumClient.chatCopySettings();
        var master = ChatCopyOption.PARTY_COMMANDS;
        var level = ChatCopyOption.PARTY_LEVEL;
        int originalMaster = settings.get(master);
        int originalLevel = settings.get(level);
        try {
            settings.set(master, 1);
            settings.set(level, 1);
            var screen = new SettingsScreen(null);
            screen.init(650, 400);
            var search = screen.children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("party_level");
            var pane = screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                    .map(AbstractContainerWidget.class::cast).findFirst().orElseThrow();
            var controls = pane.children().stream().filter(CycleButton.class::isInstance)
                    .map(CycleButton.class::cast).toList();
            assertEquals(2, controls.size());

            click(screen, controls.getFirst());
            assertFalse(level.enabled());
            assertFalse(controls.getLast().active);
            assertEquals(1, settings.get(level));

            click(screen, controls.getFirst());
            assertTrue(level.enabled());
            assertTrue(controls.getLast().active);
        } finally {
            settings.set(master, originalMaster);
            settings.set(level, originalLevel);
        }
    }
}
