package dev.skyblockcompanion.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.ClientModInitializer;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SkyBlockCompanionClientTest {
    @Test
    void declaredClientEntrypointInitializesWithoutAGameSession() throws Exception {
        ClassLoader classLoader = getClass().getClassLoader();
        JsonObject metadata;
        try (InputStream resource = classLoader.getResourceAsStream("fabric.mod.json")) {
            assertNotNull(resource, "Expected fabric.mod.json on the runtime classpath");
            metadata = JsonParser.parseReader(
                    new InputStreamReader(resource, StandardCharsets.UTF_8)).getAsJsonObject();
        }

        assertEquals("skyblock_companion", metadata.get("id").getAsString());
        assertEquals("client", metadata.get("environment").getAsString());
        String entrypointName = metadata.getAsJsonObject("entrypoints")
                .getAsJsonArray("client").get(0).getAsString();
        Class<? extends ClientModInitializer> entrypointType =
                Class.forName(entrypointName).asSubclass(ClientModInitializer.class);
        ClientModInitializer entrypoint = entrypointType.getConstructor().newInstance();
        assertDoesNotThrow(entrypoint::onInitializeClient);
    }
}
