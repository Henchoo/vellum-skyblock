package dev.celestia.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.MixinEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CelestiaClientTest {
    @Test
    void declaredClientEntrypointInitializesWithoutAGameSession() {
        var entry = FabricLoader.getInstance().getEntrypointContainers("client", ClientModInitializer.class)
                .stream().filter(container -> container.getProvider().getMetadata().getId().equals("celestia"))
                .findFirst().orElseThrow();
        assertEquals(net.fabricmc.loader.api.metadata.ModEnvironment.CLIENT, entry.getProvider().getMetadata().getEnvironment());
        ClientModInitializer entrypoint = entry.getEntrypoint();
        assertDoesNotThrow(entrypoint::onInitializeClient);
    }

    @Test
    void appliesRequiredMixinsToTheGameClasses() {
        MixinEnvironment.getCurrentEnvironment().audit();
    }
}
