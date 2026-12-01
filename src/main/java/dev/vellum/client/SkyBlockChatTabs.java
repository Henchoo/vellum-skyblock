package dev.vellum.client;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import java.util.EnumMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;

public final class SkyBlockChatTabs {
    public static final int UNREAD_COLOR = 0xFFFFDC72;

    private static ClientPacketListener connection;
    private static boolean enabled;
    private static int session;
    private static ChatChannel selected = ChatChannel.ALL;
    private static String recipient = "";
    private static final EnumMap<ChatChannel, GuiMessage> unread = new EnumMap<>(ChatChannel.class);
    private static GuiMessage newMessageMarker;

    private SkyBlockChatTabs() {}

    public static void update(Minecraft client) {
        var current = client.getConnection();
        var server = current == null ? null : current.getServerData();
        var sidebar = server == null || !ChatCopyOption.TABS.enabled() ? null : sidebar(client);
        boolean available = sidebar != null && ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString());
        if (current == connection && available == enabled) return;

        boolean wasEnabled = enabled;
        boolean wasFiltered = wasEnabled && selected != ChatChannel.ALL;
        connection = current;
        enabled = available;
        session++;
        unread.clear();
        newMessageMarker = null;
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

    public static void received(GuiMessage message, GuiMessage compacted) {
        ChatChannel channel = ChatChannel.destination(message.content().getString());
        if (compacted != null) {
            if (unread.get(channel) == compacted) unread.put(channel, message);
            if (newMessageMarker == compacted) newMessageMarker = message;
        }
        unread.putIfAbsent(channel, message);
    }

    public static void markSelectedRead() {
        GuiMessage oldest = unread.remove(selected);
        if (newMessageMarker == null) newMessageMarker = oldest;
    }

    public static GuiMessage newMessageMarker() {
        return newMessageMarker;
    }

    public static void clearNewMessageMarker() {
        newMessageMarker = null;
    }

    public static boolean unread(ChatChannel channel) {
        return unread.containsKey(channel);
    }

    public static void select(Minecraft client, ChatChannel channel) {
        if (selected == channel) return;
        markSelectedRead();
        clearNewMessageMarker();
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
