package dev.skyblockcompanion;

import net.fabricmc.api.ClientModInitializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ModEntrypointTest {
    @Test
    void clientEntrypointInitializesWithoutAGameSession() {
        ClientModInitializer entrypoint = new SkyBlockCompanion();
        assertDoesNotThrow(entrypoint::onInitializeClient);
    }
}
