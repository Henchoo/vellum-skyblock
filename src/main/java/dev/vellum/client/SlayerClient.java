package dev.vellum.client;

import dev.vellum.slayer.SlayerRecap;
import dev.vellum.chattabs.ChatChannel;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.EnumMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class SlayerClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(SlayerClient.class);
    private static final EnumMap<SlayerRecap.Type, SlayerRecap> recaps = new EnumMap<>(SlayerRecap.Type.class);
    private static UUID account;
    private static ClientPacketListener connection;
    private static ClientLevel level;

    private SlayerClient() {}

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        var current = client.getConnection();
        var server = current == null ? null : current.getServerData();
        if (server == null || !ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) return;
        updateSession(client);
        long timestamp = now();
        for (var recap : recaps.values()) {
            if (recap.observeChat(message, timestamp)) save(recap);
        }
    }

    static void show(FabricClientCommandSource source, SlayerRecap.Type type) {
        updateSession(source.getClient());
        SkyBlockChatTabs.select(source.getClient(), ChatChannel.ALL);
        source.sendFeedback(Component.literal(type.label + " Slayer" + recaps.get(type).tierLabel()).withStyle(ChatFormatting.GOLD)
                .append(Component.literal("  ·  Avg spawn / kill").withStyle(ChatFormatting.GRAY)));
        for (String line : recaps.get(type).summary()) {
            source.sendFeedback(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void updateSession(Minecraft client) {
        UUID currentAccount = client.getUser().getProfileId();
        if (!currentAccount.equals(account)) {
            recaps.values().forEach(SlayerClient::save);
            account = currentAccount;
            for (var type : SlayerRecap.Type.values()) {
                var file = FabricLoader.getInstance().getConfigDir()
                        .resolve("vellum-" + type.command() + "-" + account + ".properties");
                var recap = new SlayerRecap(type, file);
                recaps.put(type, recap);
                try {
                    recap.load();
                } catch (IOException | IllegalArgumentException exception) {
                    LOGGER.warn("Could not load {} Slayer totals", type.label, exception);
                }
            }
        }
        if (connection != client.getConnection()) {
            recaps.values().forEach(SlayerClient::save);
            connection = client.getConnection();
            recaps.values().forEach(SlayerRecap::resetSession);
        }
        if (level != client.level) {
            level = client.level;
            recaps.values().forEach(SlayerRecap::resetQuest);
        }
    }

    private static void save(SlayerRecap recap) {
        try {
            recap.save();
        } catch (IOException exception) {
            LOGGER.warn("Could not save Slayer totals", exception);
        }
    }

    private static long now() {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
    }
}
