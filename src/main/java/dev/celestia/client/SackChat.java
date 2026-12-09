package dev.celestia.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

final class SackChat {
    private SackChat() {}

    static String additions(Component message) {
        if (message.getStyle().getHoverEvent() instanceof HoverEvent.ShowText hover) {
            String text = hover.value().getString();
            if (text.startsWith("Added items:\n")) return text;
        }
        for (Component sibling : message.getSiblings()) {
            String text = additions(sibling);
            if (text != null) return text;
        }
        return null;
    }
}
