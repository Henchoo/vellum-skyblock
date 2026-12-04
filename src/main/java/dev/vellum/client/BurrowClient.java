package dev.vellum.client;

import dev.vellum.burrow.BurrowTracker;
import dev.vellum.chattabs.ChatChannel;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;

public final class BurrowClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(BurrowClient.class);
    private static Path file;
    private static BurrowTracker tracker;

    private BurrowClient() {}

    public static void observeChat(String message) {
        if (!BurrowTracker.isDigMessage(message)) return;
        var client = Minecraft.getInstance();
        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        if (server == null || !ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) return;
        long now = System.currentTimeMillis();
        updateAccount(client, now);
        tracker.record(now);
        try {
            tracker.save(file);
        } catch (IOException exception) {
            LOGGER.warn("Could not save Diana burrows", exception);
        }
    }

    static void show(FabricClientCommandSource source) {
        long now = System.currentTimeMillis();
        updateAccount(source.getClient(), now);
        var summary = tracker.summarize(now);
        String rate = summary.count() > 0 && summary.elapsedMillis() < Duration.ofMinutes(1).toMillis()
                ? "rate available after 1 minute"
                : String.format(Locale.ROOT, "%,.1f burrows/hr", summary.perHour());
        SkyBlockChatTabs.select(source.getClient(), ChatChannel.ALL);
        source.sendFeedback(Component.literal("Diana burrows (last 3 hours)").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(String.format(Locale.ROOT, "  ·  %,d burrows  ·  %s", summary.count(), rate))
                        .withStyle(ChatFormatting.GRAY)));
    }

    private static void updateAccount(Minecraft client, long now) {
        var accountFile = FabricLoader.getInstance().getConfigDir()
                .resolve("vellum-burrows-" + client.getUser().getProfileId() + ".txt");
        if (accountFile.equals(file)) return;
        file = accountFile;
        tracker = new BurrowTracker();
        try {
            tracker.load(file, now);
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Could not load Diana burrows", exception);
        }
    }
}
