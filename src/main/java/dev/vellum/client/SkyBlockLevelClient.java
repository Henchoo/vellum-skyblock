package dev.vellum.client;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.skyblocklevel.SkyBlockLevel;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

public final class SkyBlockLevelClient {
    private static final SystemToast.SystemToastId UNAVAILABLE = new SystemToast.SystemToastId();

    private SkyBlockLevelClient() {}

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        if (!SkyBlockLevel.requested(message, client.getUser().getName())) return;

        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        var sidebar = server == null ? null : SkyBlockChatTabs.sidebar(client);
        if (sidebar == null || !ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString())) return;

        var level = connection.getListedOnlinePlayers().stream()
                .map(PlayerInfo::getTabListDisplayName)
                .filter(Objects::nonNull)
                .map(Component::getString)
                .map(SkyBlockLevel::fromTabLine)
                .flatMap(Optional::stream)
                .findFirst();
        if (level.isPresent()) {
            connection.sendCommand("pchat " + level.get().partyReply());
        } else {
            SystemToast.addOrUpdate(client.gui.toastManager(), UNAVAILABLE,
                    Component.translatable("toast.vellum.skyblock_level.unavailable"),
                    Component.translatable("toast.vellum.skyblock_level.enable_widget"));
        }
    }
}
