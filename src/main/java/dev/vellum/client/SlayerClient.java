package dev.vellum.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.slayer.SlayerRecap;
import dev.vellum.chattabs.ChatChannel;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.commands.SharedSuggestionProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class SlayerClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(SlayerClient.class);
    private static final EnumMap<SlayerRecap.Type, SlayerRecap> recaps = new EnumMap<>(SlayerRecap.Type.class);
    private static UUID account;
    private static ClientPacketListener connection;
    private static ClientLevel level;

    private SlayerClient() {}

    static void registerCommands(LiteralArgumentBuilder<FabricClientCommandSource> root) {
        root.then(ClientCommands.literal("slayer")
                .executes(context -> {
                    showPicker(context.getSource());
                    return Command.SINGLE_SUCCESS;
                })
                .then(ClientCommands.literal("sven").executes(context -> {
                    show(context.getSource(), SlayerRecap.Type.WOLF);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(ClientCommands.argument("boss", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                Arrays.stream(SlayerRecap.Type.values()).map(SlayerRecap.Type::command), builder))
                        .executes(context -> showNamed(context.getSource(),
                                StringArgumentType.getString(context, "boss"), true))));
        // Keep existing typed commands and macros working without listing six root suggestions.
        root.then(ClientCommands.argument("legacySlayer", StringArgumentType.word())
                .executes(context -> showNamed(context.getSource(),
                        StringArgumentType.getString(context, "legacySlayer"), false)));
    }

    private static int showNamed(FabricClientCommandSource source, String name, boolean allowInitial)
            throws CommandSyntaxException {
        for (var type : SlayerRecap.Type.values()) {
            if (type.command().equals(name) || allowInitial && name.length() == 1 && type.command().startsWith(name)) {
                show(source, type);
                return Command.SINGLE_SUCCESS;
            }
        }
        if (allowInitial) {
            source.sendError(Component.translatable("command.vellum.slayer.unknown", name));
            return 0;
        }
        throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
    }

    private static void showPicker(FabricClientCommandSource source) {
        SkyBlockChatTabs.select(source.getClient(), ChatChannel.ALL);
        source.sendFeedback(Component.translatable("command.vellum.slayer.pick").withStyle(ChatFormatting.GOLD));
        var choices = Component.empty();
        for (var type : SlayerRecap.Type.values()) {
            if (!choices.getSiblings().isEmpty()) choices.append(Component.literal("  "));
            String command = "/vel slayer " + type.command();
            choices.append(Component.literal(type.label).withStyle(ChatFormatting.AQUA)
                    .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(command))
                            .withHoverEvent(new HoverEvent.ShowText(Component.literal(command)))));
        }
        source.sendFeedback(choices);
    }

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        var current = client.getConnection();
        var server = current == null ? null : current.getServerData();
        if (server == null || !ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) return;
        updateSession(client);
        long timestamp = now();
        for (var recap : recaps.values()) {
            if (recap.observeChat(message, timestamp, kill -> {
                if (ChatCopyOption.SLAYER_KILL_TIME.enabled()) {
                    client.gui.hud.getChat().addClientSystemMessage(killTimeMessage(kill));
                }
            })) save(recap);
        }
    }

    static Component killTimeMessage(SlayerRecap.KillTime kill) {
        String seconds = String.format(Locale.ROOT, "%.1f", kill.millis() / 1000.0);
        return Component.literal("[Vellum]").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("chat.vellum.slayer.kill_time", seconds, kill.boss())
                        .withStyle(ChatFormatting.GRAY));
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
