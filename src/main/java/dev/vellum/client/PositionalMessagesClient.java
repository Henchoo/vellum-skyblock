package dev.vellum.client;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeons.PositionalMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.scores.PlayerTeam;

final class PositionalMessagesClient {
    private static final PositionalMessages TRACKER = new PositionalMessages();
    private static ClientLevel level;

    private PositionalMessagesClient() {}

    static void tick(Minecraft client) {
        if (level != client.level) {
            TRACKER.reset();
            level = client.level;
        }
        if (!ChatCopyOption.POSITIONAL_MESSAGES.enabled() || client.player == null
                || client.player.isSpectator() || level == null) {
            TRACKER.reset();
            return;
        }

        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        if (server == null) return;
        String host = ServerAddress.parseString(server.ip).getHost();
        var sidebar = SkyBlockChatTabs.sidebar(client);
        if (sidebar == null || !ChatChannel.isSkyBlock(host, sidebar.getDisplayName().getString())) return;

        var scoreboard = level.getScoreboard();
        boolean floorSeven = scoreboard.listPlayerScores(sidebar).stream()
                .filter(entry -> !entry.isHidden())
                .map(entry -> PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName()))
                .anyMatch(line -> PositionalMessages.floorSeven(line.getString()));
        if (!floorSeven) return;

        var route = PositionalMessages.Route.values()[ChatCopyOption.POSITIONAL_MESSAGE_ROUTE.value()];
        var messages = VellumClient.positionMessages();
        for (var trigger : TRACKER.enter(route, client.player.getX(), client.player.getY(), client.player.getZ())) {
            PartyChat.announce(connection, messages.messageToSend(trigger));
        }
    }
}
