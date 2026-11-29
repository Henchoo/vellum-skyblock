package dev.skyblockcompanion.client;

import com.mojang.brigadier.Command;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.helditem.HeldItemOption;
import dev.skyblockcompanion.modelscale.ModelScales;
import dev.skyblockcompanion.settings.IntegerSettings;
import dev.skyblockcompanion.settings.SettingFavorites;
import dev.skyblockcompanion.settings.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkyBlockCompanionClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("skyblock_companion");

    public static ModelScales modelScales() {
        return ModelScaleConfig.INSTANCE;
    }

    private static final class ModelScaleConfig {
        private static final ModelScales INSTANCE = new ModelScales(
                FabricLoader.getInstance().getConfigDir().resolve("skyblock_companion-model-scales.properties"));
    }

    public static IntegerSettings<HeldItemOption> heldItemSettings() {
        return HeldItemConfig.INSTANCE;
    }

    private static final class HeldItemConfig {
        private static final IntegerSettings<HeldItemOption> INSTANCE = new IntegerSettings<>(
                FabricLoader.getInstance().getConfigDir().resolve("skyblock_companion-held-item.properties"),
                HeldItemOption.class);
    }

    public static IntegerSettings<ChatCopyOption> chatCopySettings() {
        return ChatCopyConfig.INSTANCE;
    }

    private static final class ChatCopyConfig {
        private static final IntegerSettings<ChatCopyOption> INSTANCE = new IntegerSettings<>(
                FabricLoader.getInstance().getConfigDir().resolve("skyblock_companion-chat.properties"),
                ChatCopyOption.class);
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
        ClientTickEvents.END_CLIENT_TICK.register(BlazeSlayerClient::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal("vellum")
                        .then(ClientCommands.literal("blaze").executes(context -> {
                            BlazeSlayerClient.show(context.getSource());
                            return Command.SINGLE_SUCCESS;
                        })).executes(context -> {
                            var client = context.getSource().getClient();
                            // Open after chat finishes handling the submitted command.
                            client.schedule(() -> client.gui.setScreen(new SettingsScreen(null)));
                            return Command.SINGLE_SUCCESS;
                        })));
        LOGGER.info("Vellum initialized");
    }
}
