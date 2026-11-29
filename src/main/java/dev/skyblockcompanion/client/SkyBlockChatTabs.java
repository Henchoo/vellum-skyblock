package dev.skyblockcompanion.client;

import dev.skyblockcompanion.chattabs.ChatChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;

public final class SkyBlockChatTabs {
    private static ClientPacketListener connection;
    private static boolean enabled;
    private static int session;
    private static ChatChannel selected = ChatChannel.ALL;
    private static String recipient = "";

    private SkyBlockChatTabs() {}

    public static void update(Minecraft client) {
        var current = client.getConnection();
        var server = current == null ? null : current.getServerData();
        var sidebar = server == null || client.level == null ? null
                : client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        boolean available = sidebar != null && ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString());
        if (current == connection && available == enabled) return;

        boolean wasEnabled = enabled;
        boolean wasFiltered = wasEnabled && selected != ChatChannel.ALL;
        connection = current;
        enabled = available;
        session++;
        selected = ChatChannel.ALL;
        recipient = "";
        if (wasEnabled) client.gui.hud.getChat().discardDraft();
        if (wasFiltered) client.gui.hud.getChat().rescaleChat();
    }

    private static Objective sidebar(Minecraft client) {
        if (client.level == null || client.player == null) return null;
        var scoreboard = client.level.getScoreboard();
        var team = scoreboard.getPlayersTeam(client.player.getScoreboardName());
        if (team != null) {
            var teamSidebar = team.getColor().map(color -> scoreboard.getDisplayObjective(color.displaySlot()));
            if (teamSidebar.isPresent()) return teamSidebar.get();
        }
        return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static int session() {
        return session;
    }

    public static ChatChannel selected() {
        return selected;
    }

    public static void select(Minecraft client, ChatChannel channel) {
        if (selected == channel) return;
        selected = channel;
        client.gui.hud.getChat().rescaleChat();
    }

    public static String recipient() {
        return recipient;
    }

    public static void setRecipient(String name) {
        recipient = name;
    }
}
