package dev.skyblockcompanion.client;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.helditem.HeldItemOption;
import dev.skyblockcompanion.modelscale.ModelScales;
import dev.skyblockcompanion.settings.IntegerSettings;
import net.fabricmc.api.ClientModInitializer;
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

    @Override
    public void onInitializeClient() {
        LOGGER.info("Vellum initialized");
    }
}
