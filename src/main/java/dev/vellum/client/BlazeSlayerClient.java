package dev.vellum.client;

import dev.vellum.blazeslayer.BlazeRecap;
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
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class BlazeSlayerClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(BlazeSlayerClient.class);
    private static BlazeRecap recap;
    private static UUID account;
    private static ClientPacketListener connection;
    private static ClientLevel level;

    private BlazeSlayerClient() {}

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        var current = client.getConnection();
        var server = current == null ? null : current.getServerData();
        if (server == null || !ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) return;
        updateSession(client);
        if (recap.observeChat(message, now())) save();
    }

    static void show(FabricClientCommandSource source) {
        updateSession(source.getClient());
        SkyBlockChatTabs.select(source.getClient(), ChatChannel.ALL);
        source.sendFeedback(Component.literal("Blaze Slayer").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("  ·  Median spawn / kill").withStyle(ChatFormatting.GRAY)));
        for (String line : recap.summary()) {
            source.sendFeedback(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void updateSession(Minecraft client) {
        UUID currentAccount = client.getUser().getProfileId();
        if (!currentAccount.equals(account)) {
            if (recap != null) save();
            account = currentAccount;
            recap = new BlazeRecap(FabricLoader.getInstance().getConfigDir()
                    .resolve("vellum-blaze-" + account + ".properties"));
            try {
                recap.load();
            } catch (IOException | IllegalArgumentException exception) {
                LOGGER.warn("Could not load Blaze Slayer totals", exception);
            }
        }
        if (connection != client.getConnection()) {
            save();
            connection = client.getConnection();
            recap.resetSession();
        }
        if (level != client.level) {
            level = client.level;
            recap.resetQuest();
        }
    }

    private static void save() {
        try {
            recap.save();
        } catch (IOException exception) {
            LOGGER.warn("Could not save Blaze Slayer totals", exception);
        }
    }

    private static long now() {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
    }
}
