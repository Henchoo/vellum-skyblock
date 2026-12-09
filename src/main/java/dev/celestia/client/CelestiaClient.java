package dev.celestia.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import dev.celestia.chat.ChatHistory;
import dev.celestia.chat.PartyCommands;
import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.chattabs.ChatChannel;
import dev.celestia.helditem.HeldItemOption;
import dev.celestia.modelscale.ModelScales;
import dev.celestia.settings.IntegerSettings;
import dev.celestia.settings.SettingFavorites;
import dev.celestia.settings.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CelestiaClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("celestia");

    public static ModelScales modelScales() {
        return ModelScaleConfig.INSTANCE;
    }

    private static final class ModelScaleConfig {
        private static final ModelScales INSTANCE = new ModelScales(
                FabricLoader.getInstance().getConfigDir().resolve("celestia-model-scales.properties"));
    }

    public static IntegerSettings<HeldItemOption> heldItemSettings() {
        return HeldItemConfig.INSTANCE;
    }

    private static final class HeldItemConfig {
        private static final IntegerSettings<HeldItemOption> INSTANCE = new IntegerSettings<>(
                FabricLoader.getInstance().getConfigDir().resolve("celestia-held-item.properties"),
                HeldItemOption.class);
    }

    public static IntegerSettings<ChatCopyOption> chatCopySettings() {
        return ChatCopyConfig.INSTANCE;
    }

    private static final class ChatCopyConfig {
        private static final IntegerSettings<ChatCopyOption> INSTANCE = new IntegerSettings<>(
                FabricLoader.getInstance().getConfigDir().resolve("celestia-chat-options.properties"),
                ChatCopyOption.class, ChatCopyOption.previousOptions());
    }

    public static SettingFavorites settingFavorites() {
        return FavoritesConfig.INSTANCE;
    }

    private static final class FavoritesConfig {
        private static final SettingFavorites INSTANCE = new SettingFavorites(
                FabricLoader.getInstance().getConfigDir().resolve("celestia-favorite-settings.txt"));
    }

    @Override
    public void onInitializeClient() {
        CelestiaKeybind.register();
        SlotLockingClient.register();
        MissingEnchantsClient.register();
        ClientTickEvents.END_CLIENT_TICK.register(DungeonsClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SkyBlockChatTabs::update);
        ClientTickEvents.END_CLIENT_TICK.register(MiningFiestaClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SlayerClient::tickDrops);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                ((ChatHistory) client.gui.hud.getChat()).celestia$load());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> registerCommands(dispatcher));
        LOGGER.info("Celestia initialized");
    }

    public static String version() {
        return ModVersion.VALUE;
    }

    private static final class ModVersion {
        private static final String VALUE = FabricLoader.getInstance().getModContainer("celestia").orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
    }

    public static void observePartyCommands(String message) {
        String reply = PartyCommands.reply(message, version());
        if (reply.isEmpty()) return;
        var connection = Minecraft.getInstance().getConnection();
        var server = connection == null ? null : connection.getServerData();
        if (server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            connection.sendCommand("pchat " + reply);
        }
    }

    static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        var root = ClientCommands.literal("celestia").executes(context -> {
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
        root.then(ClientCommands.literal("reloadrei").executes(context -> ReiReloadClient.reload(context.getSource())));
        SlayerClient.registerCommands(root);
        var celestia = dispatcher.register(root);
        dispatcher.register(ClientCommands.literal("cel").executes(celestia.getCommand()).redirect(celestia));
    }
}
