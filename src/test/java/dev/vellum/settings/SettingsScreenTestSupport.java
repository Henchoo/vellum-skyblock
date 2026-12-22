package dev.vellum.settings;

import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.Comparator;
import java.util.stream.Stream;

final class SettingsScreenTestSupport {
    private SettingsScreenTestSupport() {}

    static AbstractContainerWidget contentPane(SettingsScreen screen) {
        return screen.children().stream().filter(AbstractContainerWidget.class::isInstance)
                .map(AbstractContainerWidget.class::cast)
                .max(Comparator.comparingInt(AbstractContainerWidget::getX)).orElseThrow();
    }

    static Button button(SettingsScreen screen, String key) {
        return screen.children().stream().flatMap(child -> child instanceof AbstractContainerWidget container
                        ? container.children().stream() : Stream.of(child))
                .filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getMessage().getContents() instanceof TranslatableContents label
                        && label.getKey().equals(key)).findFirst().orElseThrow();
    }
}
