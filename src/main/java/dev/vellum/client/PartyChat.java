package dev.vellum.client;

import dev.vellum.chat.PartyCommands;
import net.minecraft.client.multiplayer.ClientPacketListener;

final class PartyChat {
    private PartyChat() {}

    static void reply(ClientPacketListener connection, String message) {
        if (message == null || message.isBlank()) return;
        announce(connection, PartyCommands.formatReply(message));
    }

    static void announce(ClientPacketListener connection, String message) {
        if (!message.isBlank()) connection.sendCommand("pchat " + message);
    }
}
