package dev.skyblockcompanion;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkyBlockCompanion implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("skyblock_companion");

    @Override
    public void onInitializeClient() {
        LOGGER.info("SkyBlock Companion initialized");
    }
}
