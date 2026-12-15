package dev.vellum.client;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeons.PositionalMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class PositionalMessagesClient {
    private static final PositionalMessages TRACKER = new PositionalMessages();
    private static ClientLevel level;

    private PositionalMessagesClient() {}

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        updateLevel(client.level);
        var server = client.getCurrentServer();
        if (level != null && server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            TRACKER.observeChat(message);
        }
    }

    static void tick(Minecraft client) {
        updateLevel(client.level);
        if (!ChatCopyOption.POSITIONAL_MESSAGES.enabled() || !TRACKER.inBossRun()
                || client.player == null || client.player.isSpectator()) {
            TRACKER.reset();
            return;
        }

        var connection = client.getConnection();
        if (connection == null) return;

        var route = PositionalMessages.Route.values()[ChatCopyOption.POSITIONAL_MESSAGE_ROUTE.value()];
        var messages = VellumClient.positionMessages();
        for (var trigger : TRACKER.enter(route, client.player.getX(), client.player.getY(), client.player.getZ())) {
            PartyChat.announce(connection, messages.messageToSend(trigger));
        }
    }

    private static void updateLevel(ClientLevel currentLevel) {
        if (level != currentLevel) {
            TRACKER.resetRun();
            level = currentLevel;
        }
    }
}
