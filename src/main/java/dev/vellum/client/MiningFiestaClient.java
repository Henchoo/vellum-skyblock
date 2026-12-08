package dev.vellum.client;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.miningfiesta.MiningFiesta;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public final class MiningFiestaClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(MiningFiestaClient.class);
    private static UUID account;
    private static MiningFiesta fiesta;
    private static ClientPacketListener miningConnection;
    private static long lastMiningInput;

    private MiningFiestaClient() {}

    static void tick(Minecraft client) {
        if (client.getConnection() != miningConnection) {
            miningConnection = client.getConnection();
            lastMiningInput = 0;
        }
        if (miningConnection != null && client.gui.screen() == null && client.options.keyAttack.isDown()
                && client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK) {
            lastMiningInput = Instant.now().getEpochSecond();
        }
    }

    public static void observeChat(Component message) {
        var client = Minecraft.getInstance();
        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        if (server == null) return;
        String host = ServerAddress.parseString(server.ip).getHost();
        if (!ChatChannel.isHypixel(host)) return;

        String text = message.getString();
        String command = ChatChannel.partyMessage(text);
        boolean sackMessage = text.startsWith("[Sacks]");
        if (!sackMessage && !command.startsWith("!")) return;

        var sidebar = SkyBlockChatTabs.sidebar(client);
        boolean skyBlock = sidebar != null && ChatChannel.isSkyBlock(host, sidebar.getDisplayName().getString());
        if (sackMessage && !skyBlock) return;
        var tracker = tracker(client);
        long timestamp = Instant.now().getEpochSecond();
        if (sackMessage) {
            String additions = findSackAdditions(message);
            if (additions == null) return;
            try {
                tracker.observeSackAdditions(additions, timestamp, connection == miningConnection ? lastMiningInput : 0);
            } catch (IOException exception) {
                LOGGER.warn("Could not save Mining Fiesta totals", exception);
            }
        } else {
            String reply = tracker.reply(command, timestamp, skyBlock);
            if (!reply.isEmpty()) connection.sendCommand("pchat " + reply);
        }
    }

    static void show(FabricClientCommandSource source) {
        var client = source.getClient();
        var summary = tracker(client).summary(Instant.now().getEpochSecond());
        SkyBlockChatTabs.select(client, ChatChannel.ALL);
        source.sendFeedback(totalLine("Glossy Gemstones", summary.glossyGemstones()));
        source.sendFeedback(totalLine("Refined Minerals", summary.refinedMinerals()));
    }

    static Component totalLine(String label, int count) {
        return Component.literal("[Vellum]").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(String.format(Locale.ROOT, " %s: %,d", label, count))
                        .withStyle(ChatFormatting.GRAY));
    }

    private static MiningFiesta tracker(Minecraft client) {
        UUID profileId = client.getUser().getProfileId();
        if (!profileId.equals(account)) {
            fiesta = new MiningFiesta(FabricLoader.getInstance().getConfigDir()
                    .resolve("vellum-mining-fiesta-" + profileId + ".properties"));
            account = profileId;
        }
        return fiesta;
    }

    private static String findSackAdditions(Component message) {
        if (message.getStyle().getHoverEvent() instanceof HoverEvent.ShowText hover) {
            String text = hover.value().getString();
            if (text.startsWith("Added items:\n")) return text;
        }
        for (Component sibling : message.getSiblings()) {
            String text = findSackAdditions(sibling);
            if (text != null) return text;
        }
        return null;
    }
}
