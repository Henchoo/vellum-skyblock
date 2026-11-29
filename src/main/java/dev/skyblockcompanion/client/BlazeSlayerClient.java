package dev.skyblockcompanion.client;

import dev.skyblockcompanion.blazeslayer.BlazeRecap;
import dev.skyblockcompanion.chattabs.ChatChannel;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Comparator;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class BlazeSlayerClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(BlazeSlayerClient.class);
    private static BlazeRecap recap;
    private static UUID account;
    private static ClientPacketListener connection;
    private static ClientLevel level;

    private BlazeSlayerClient() {}

    static void tick(Minecraft client) {
        updateSession(client);
        var sidebar = SkyBlockChatTabs.sidebar(client);
        var server = connection == null ? null : connection.getServerData();
        if (sidebar == null || server == null || !ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString())) {
            recap.resetQuest();
            if (sidebar != null) recap.breakChain();
            return;
        }

        var scoreboard = client.level.getScoreboard();
        var lines = scoreboard.listPlayerScores(sidebar).stream()
                .filter(entry -> !entry.isHidden())
                .sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed()
                        .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
                .limit(15)
                .map(entry -> PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()),
                        entry.ownerName()).getString())
                .toList();
        recap.observeSidebar(lines, now());
    }

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        updateSession(client);
        if (recap.observeChat(message, now())) save();
    }

    static void show(FabricClientCommandSource source) {
        updateSession(source.getClient());
        SkyBlockChatTabs.select(source.getClient(), ChatChannel.ALL);
        source.sendFeedback(Component.literal("Blaze Slayer Recap").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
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
