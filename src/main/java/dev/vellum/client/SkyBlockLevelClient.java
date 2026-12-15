package dev.vellum.client;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.chatcopy.ChatCopyOption;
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
        if (!SkyBlockLevel.requested(message) || !ChatCopyOption.PARTY_LEVEL.enabled()) return;

        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        if (server == null) return;
        String host = ServerAddress.parseString(server.ip).getHost();
        if (!ChatChannel.isHypixel(host)) return;

        var sidebar = SkyBlockChatTabs.sidebar(client);
        boolean skyBlock = sidebar != null && ChatChannel.isSkyBlock(host, sidebar.getDisplayName().getString());
        Optional<SkyBlockLevel> level = skyBlock ? connection.getListedOnlinePlayers().stream()
                .map(PlayerInfo::getTabListDisplayName)
                .filter(Objects::nonNull)
                .map(Component::getString)
                .map(SkyBlockLevel::fromTabLine)
                .flatMap(Optional::stream)
                .findFirst() : Optional.empty();
        if (level.isPresent()) {
            PartyChat.reply(connection, level.get().partyReply());
            return;
        }
        PartyChat.reply(connection, "SkyBlock level unavailable");
        if (skyBlock) {
            SystemToast.addOrUpdate(client.gui.toastManager(), UNAVAILABLE,
                    Component.translatable("toast.vellum.skyblock_level.unavailable"),
                    Component.translatable("toast.vellum.skyblock_level.enable_widget"));
        }
    }
}
