package dev.vellum.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.vellum.slayer.SlayerRecap;
import dev.vellum.slayer.SlayerDrops;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.chatcopy.ChatCopyOption;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class SlayerClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(SlayerClient.class);
    private static final EnumMap<SlayerRecap.Type, SlayerRecap> recaps = new EnumMap<>(SlayerRecap.Type.class);
    private static UUID account;
    private static SlayerDrops drops;
    private static ClientPacketListener connection;
    private static ClientLevel level;

    private SlayerClient() {}

    static void registerCommands(LiteralArgumentBuilder<FabricClientCommandSource> root) {
        root.then(ClientCommands.literal("drop")
                .then(manualSlayerCommand("add", 1, false))
                .then(manualSlayerCommand("remove", -1, false)));
        root.then(ClientCommands.literal("boss")
                .then(manualSlayerCommand("add", 1, true))
                .then(manualSlayerCommand("remove", -1, true)));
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

    private static LiteralArgumentBuilder<FabricClientCommandSource> manualSlayerCommand(
            String action, int sign, boolean boss) {
        var name = ClientCommands.argument("name", StringArgumentType.string());
        if (boss) {
            name.suggests((context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(SlayerRecap.Type.values()).map(SlayerRecap.Type::command),
                    builder));
        }
        var count = ClientCommands.argument("count", IntegerArgumentType.integer(1))
                .executes(context -> adjustManualSlayerCount(context.getSource(),
                        StringArgumentType.getString(context, "name"),
                        sign * IntegerArgumentType.getInteger(context, "count"), boss, 0, null));
        if (!boss && sign > 0) {
            var size = ClientCommands.argument("itemsPerDrop", IntegerArgumentType.integer(1))
                    .executes(context -> adjustManualSlayerCount(context.getSource(),
                            StringArgumentType.getString(context, "name"),
                            IntegerArgumentType.getInteger(context, "count"), false,
                            IntegerArgumentType.getInteger(context, "itemsPerDrop"), null));
            count.then(size.then(firstDropOption(true)));
            count.then(firstDropOption(false));
        }
        return ClientCommands.literal(action).then(name.then(count));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> firstDropOption(boolean hasSize) {
        var first = ClientCommands.literal("first");
        first.executes(context -> addFirstDrop(context, hasSize, ""));
        first.then(ClientCommands.argument("source", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(SlayerRecap.Type.values()).map(SlayerRecap.Type::command), builder))
                .executes(context -> addFirstDrop(context, hasSize, StringArgumentType.getString(context, "source"))));
        return first;
    }

    private static int addFirstDrop(com.mojang.brigadier.context.CommandContext<FabricClientCommandSource> context,
                                    boolean hasSize, String source) {
        return adjustManualSlayerCount(context.getSource(), StringArgumentType.getString(context, "name"),
                IntegerArgumentType.getInteger(context, "count"), false,
                hasSize ? IntegerArgumentType.getInteger(context, "itemsPerDrop") : 0, source);
    }
    private static int adjustManualSlayerCount(FabricClientCommandSource source, String name, int change,
                                               boolean boss, int itemsPerDrop, String firstSource) {
        updateSession(source.getClient());
        try {
            var adjustment = boss ? drops.adjustManualBosses(name, change) : drops.adjustManualDrops(name, change, itemsPerDrop, firstSource);
            if (adjustment == null) {
                source.sendError(Component.translatable(boss ? "command.vellum.slayer.unknown" : "command.vellum.drop.unknown", name));
                return 0;
            }
            source.sendFeedback(manualAdjustmentFeedback(adjustment, change, boss));
            return Command.SINGLE_SUCCESS;
        } catch (SlayerDrops.FirstDropException exception) {
            source.sendError(Component.literal(exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            source.sendError(Component.translatable(boss ? "command.vellum.boss.emblem_total" : "command.vellum.drop.stack_size"));
        } catch (IllegalStateException exception) {
            String error = boss ? "command.vellum.boss.invalid_total" : change > 0
                    ? "command.vellum.drop.not_enough_kills" : "command.vellum.drop.not_enough_manual";
            source.sendError(Component.translatable(error));
        } catch (IOException exception) {
            LOGGER.warn("Could not save the manual Slayer change", exception);
            source.sendError(Component.translatable("command.vellum.drop.save_failed"));
        }
        return 0;
    }

    static Component manualAdjustmentFeedback(SlayerDrops.ManualAdjustment adjustment, int change, boolean boss) {
        String subject = boss ? "boss" : "drop";
        String action = change > 0 ? "added" : "removed";
        int count = Math.abs(change);
        String key = "command.vellum." + subject + "." + action + (boss && count == 1 ? "_one" : "");
        var confirmation = Component.translatable(key, count, adjustment.name())
                .withStyle(change > 0 ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
        return Component.empty().append(confirmation)
                .append(Component.literal(" " + adjustment.summary()).withStyle(ChatFormatting.GRAY));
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
            if (recap.observeChat(message, timestamp)) save(recap);
        }
    }

    public static void observeDropChat(Component chat) {
        var client = Minecraft.getInstance();
        var current = client.getConnection();
        var server = current == null ? null : current.getServerData();
        if (server == null) return;
        var sidebar = SkyBlockChatTabs.sidebar(client);
        if (sidebar == null || !ChatChannel.isSkyBlock(ServerAddress.parseString(server.ip).getHost(),
                sidebar.getDisplayName().getString())) return;
        updateSession(client);
        long timestamp = now();
        String message = chat.getString();
        if (drops.observeChat(message, timestamp)) saveDrops();
        if (message.startsWith("[Sacks]")) {
            String additions = SackChat.additions(chat);
            if (additions != null && drops.observeSackAdditions(additions, timestamp)) {
                saveDrops();
            }
        }
        if (ChatCopyOption.PARTY_SLAYER.enabled()) PartyChat.reply(current, drops.partyReply(message));
    }

    static void tickDrops(Minecraft client) {
        var screen = client.gui.screen();
        if (screen instanceof ContainerScreen container && container.getTitle().getString().equals("Emblems")) {
            observeEmblems(client, container);
        }
        if (drops == null) return;
        if (connection != client.getConnection() || level != client.level) updateSession(client);
        long timestamp = now();
        if (client.player == null || !drops.watchingInventory(timestamp)) return;
        boolean canCreditLoot = screen == null || screen instanceof ChatScreen;
        var inventory = client.player.getInventory();
        var snapshot = new HashMap<String, Integer>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            String name = commonDropName(stack);
            if (name != null) snapshot.merge(name, stack.getCount(), Integer::sum);
        }
        if (drops.observeInventory(snapshot, timestamp, canCreditLoot)) saveDrops();
    }

    private static void observeEmblems(Minecraft client, ContainerScreen screen) {
        var server = client.getCurrentServer();
        var sidebar = SkyBlockChatTabs.sidebar(client);
        if (server == null || sidebar == null || !ChatChannel.isSkyBlock(ServerAddress.parseString(server.ip).getHost(),
                sidebar.getDisplayName().getString())) return;
        updateSession(client);
        boolean changed = false;
        var menu = screen.getMenu();
        for (int slot = 0; slot < menu.getRowCount() * 9; slot++) {
            var lore = menu.getSlot(slot).getItem().get(DataComponents.LORE);
            if (lore != null) {
                changed |= drops.observeEmblemTooltip(lore.lines().stream().map(Component::getString).toList(), recaps);
            }
        }
        if (changed) saveDrops();
    }

    private static String commonDropName(ItemStack stack) {
        String name = stack.getHoverName().getString();
        if (name.equals("Enchanted Book Bundle")) {
            var lore = stack.get(DataComponents.LORE);
            if (lore != null && lore.lines().stream().anyMatch(line -> line.getString().contains("Quantum III"))) {
                return "Quantum III";
            }
        }
        return SlayerDrops.commonDropName(name);
    }

    private static void saveDrops() {
        try {
            drops.save();
        } catch (IOException exception) {
            LOGGER.warn("Could not save Slayer drop counts", exception);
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
            drops = new SlayerDrops(FabricLoader.getInstance().getConfigDir()
                    .resolve("vellum-slayer-drops-" + account + ".properties"));
            try {
                drops.load();
            } catch (IOException | IllegalArgumentException exception) {
                LOGGER.warn("Could not load Slayer drop counts", exception);
            }
            for (var type : SlayerRecap.Type.values()) {
                var file = FabricLoader.getInstance().getConfigDir()
                        .resolve("vellum-" + type.command() + "-" + account + ".properties");
                var recap = new SlayerRecap(type, file);
                recaps.put(type, recap);
                try {
                    recap.load();
                    drops.seedRateHistory(type, recap.trackedKills(), recap.trackedTierFiveKills());
                    drops.setManualDropTier(type, recap.onlyTrackedTier());
                } catch (IOException | IllegalArgumentException exception) {
                    LOGGER.warn("Could not load {} Slayer totals", type.label, exception);
                }
            }
        }
        if (connection != client.getConnection()) {
            recaps.values().forEach(SlayerClient::save);
            connection = client.getConnection();
            recaps.values().forEach(SlayerRecap::resetSession);
            drops.resetQuest();
        }
        if (level != client.level) {
            level = client.level;
            recaps.values().forEach(SlayerRecap::resetQuest);
            drops.resetQuest();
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
