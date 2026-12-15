package dev.vellum.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import dev.vellum.chat.ChatHistory;
import dev.vellum.chat.PartyCommands;
import dev.vellum.chat.PartyRejoin;
import dev.vellum.chat.PartySleep;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeons.PositionMessageSettings;
import dev.vellum.helditem.HeldItemOption;
import dev.vellum.modelscale.ModelScales;
import dev.vellum.settings.IntegerSettings;
import dev.vellum.settings.SettingFavorites;
import dev.vellum.settings.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VellumClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("vellum");
    private static final PartyRejoin PARTY_REJOIN = new PartyRejoin();
    private static final PartySleep PARTY_SLEEP = new PartySleep();
    private static ClientPacketListener partyConnection;

    public static ModelScales modelScales() {
        return ModelScaleConfig.INSTANCE;
    }

    private static final class ModelScaleConfig {
        private static final ModelScales INSTANCE = new ModelScales(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-model-scales.properties"));
    }

    public static IntegerSettings<HeldItemOption> heldItemSettings() {
        return HeldItemConfig.INSTANCE;
    }

    private static final class HeldItemConfig {
        private static final IntegerSettings<HeldItemOption> INSTANCE = new IntegerSettings<>(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-held-item.properties"),
                HeldItemOption.class);
    }

    public static IntegerSettings<ChatCopyOption> chatCopySettings() {
        return ChatCopyConfig.INSTANCE;
    }

    private static final class ChatCopyConfig {
        private static final IntegerSettings<ChatCopyOption> INSTANCE = new IntegerSettings<>(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-chat-options.properties"),
                ChatCopyOption.class, ChatCopyOption.previousOptions());
    }

    public static PositionMessageSettings positionMessages() {
        return PositionMessageConfig.INSTANCE;
    }

    private static final class PositionMessageConfig {
        private static final PositionMessageSettings INSTANCE = new PositionMessageSettings(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-positional-messages.properties"));
    }

    public static SettingFavorites settingFavorites() {
        return FavoritesConfig.INSTANCE;
    }

    private static final class FavoritesConfig {
        private static final SettingFavorites INSTANCE = new SettingFavorites(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-favorite-settings.txt"));
    }

    @Override
    public void onInitializeClient() {
        VellumKeybind.register();
        SlotLockingClient.register();
        MissingEnchantsClient.register();
        ClientTickEvents.END_CLIENT_TICK.register(DungeonsClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(PositionalMessagesClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SkyBlockChatTabs::update);
        ClientTickEvents.END_CLIENT_TICK.register(MiningFiestaClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SlayerClient::tickDrops);
        ClientTickEvents.END_CLIENT_TICK.register(VellumClient::tickPartyRejoin);
        ClientTickEvents.END_CLIENT_TICK.register(AccessoryPowerClient::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                ((ChatHistory) client.gui.hud.getChat()).vellum$load());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> registerCommands(dispatcher));
        LOGGER.info("Vellum initialized");
    }

    public static String version() {
        return ModVersion.VALUE;
    }

    private static final class ModVersion {
        private static final String VALUE = FabricLoader.getInstance().getModContainer("vellum").orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
    }

    private static ClientPacketListener partyConnection(Minecraft client) {
        var connection = client.getConnection();
        if (connection != partyConnection) {
            PARTY_REJOIN.reset();
            PARTY_SLEEP.reset();
            AccessoryPowerClient.cancelLookup();
            partyConnection = connection;
        }
        return connection;
    }

    private static void tickPartyRejoin(Minecraft client) {
        var connection = partyConnection(client);
        if (connection == null) return;
        if (!ChatCopyOption.PARTY_MAGICAL_POWER.enabled()) AccessoryPowerClient.cancelLookup();
        String command = PARTY_REJOIN.tick(PARTY_SLEEP.isLeader(client.getUser().getName()),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime()));
        if (command != null) connection.sendCommand(command);
    }

    public static void observePartyCommands(String message) {
        var client = Minecraft.getInstance();
        var connection = partyConnection(client);
        var server = connection == null ? null : connection.getServerData();
        if (server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            long now = TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
            String localPlayer = client.getUser().getName();
            var sleep = PARTY_SLEEP.observe(message, localPlayer);
            if (ChatCopyOption.PARTY_SLEEP.enabled()) {
                PartyChat.reply(connection, sleep.partyMessage());
                if (!sleep.localMessage().isEmpty()) {
                    client.gui.hud.setOverlayMessage(Component.literal(sleep.localMessage()), false);
                }
            }
            if (PartyCommands.changesParty(message)) AccessoryPowerClient.cancelLookup();
            if (ChatCopyOption.PARTY_MAGICAL_POWER.enabled() && PartyCommands.requestsMagicalPower(message)) {
                AccessoryPowerClient.reply(client, connection);
            }
            String request = ChatChannel.partyMessage(message).strip().toLowerCase(java.util.Locale.ROOT);
            switch (request) {
                case "!sleep" -> {
                    if (ChatCopyOption.PARTY_SLEEP.enabled()) PartyChat.reply(connection, PartyCommands.reply(message, version()));
                }
                case "!vellum" -> {
                    if (ChatCopyOption.PARTY_VERSION.enabled()) PartyChat.reply(connection, PartyCommands.reply(message, version()));
                }
                case "!vhelp" -> {
                    if (ChatCopyOption.PARTY_HELP.enabled()) PartyChat.reply(connection, PartyCommands.helpReply(
                            ChatCopyOption.PARTY_VERSION.enabled(), ChatCopyOption.PARTY_LEVEL.enabled(),
                            ChatCopyOption.PARTY_MAGICAL_POWER.enabled(), ChatCopyOption.PARTY_SLEEP.enabled(),
                            ChatCopyOption.PARTY_GLOSSY.enabled(), ChatCopyOption.PARTY_MINERALS.enabled(),
                            ChatCopyOption.PARTY_SLAYER.enabled()));
                }
            }
            String command = PARTY_REJOIN.observe(message, localPlayer, PARTY_SLEEP.isLeader(localPlayer), now,
                    ChatCopyOption.PARTY_REJOIN.enabled());
            if (command != null) connection.sendCommand(command);
        }
    }

    static Component partyRosterFeedback(PartySleep party) {
        var members = party.knownMembers();
        if (members.isEmpty()) return Component.translatable("command.vellum.party.empty");

        var names = Component.empty();
        for (String member : members) {
            if (!names.getSiblings().isEmpty()) names.append(", ");
            names.append(party.isLeader(member)
                    ? Component.translatable("command.vellum.party.leader", member)
                    : Component.literal(member));
        }
        return Component.translatable("command.vellum.party.roster", members.size(), names);
    }

    static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        var root = ClientCommands.literal("vellum").executes(context -> {
            var client = context.getSource().getClient();
            // Open after chat finishes handling the submitted command.
            client.schedule(() -> client.gui.setScreen(new SettingsScreen(null)));
            return Command.SINGLE_SUCCESS;
        });
        root.then(ClientCommands.literal("burrow").executes(context -> {
            BurrowClient.show(context.getSource());
            return Command.SINGLE_SUCCESS;
        }));
        root.then(ClientCommands.literal("fiesta").executes(context -> {
            MiningFiestaClient.show(context.getSource());
            return Command.SINGLE_SUCCESS;
        }));
        root.then(ClientCommands.literal("party").executes(context -> {
            var source = context.getSource();
            partyConnection(source.getClient());
            source.sendFeedback(partyRosterFeedback(PARTY_SLEEP));
            return Command.SINGLE_SUCCESS;
        }));
        root.then(ClientCommands.literal("reloadrei").executes(context -> ReiReloadClient.reload(context.getSource())));
        root.then(ClientCommands.literal("test").then(ClientCommands.literal("positional")
                .executes(context -> PositionalMessagesClient.togglePreview(context.getSource()))));
        SlayerClient.registerCommands(root);
        var vellum = dispatcher.register(root);
        dispatcher.register(ClientCommands.literal("vel").executes(vellum.getCommand()).redirect(vellum));
    }
}
