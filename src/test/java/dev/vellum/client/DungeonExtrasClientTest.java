package dev.vellum.client;

import com.mojang.brigadier.CommandDispatcher;
import dev.vellum.dungeonextras.blaze.BlazeOverlapVisual;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DungeonExtrasClientTest {
    @AfterEach
    void clearTestMode() {
        BlazeOverlapVisual.stopTesting();
    }

    @Test
    void bothAliasesToggleLocalTestModeAndKeepExistingTestCommands() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();

        var root = dispatcher.register(ClientCommands.literal("vellum").then(ClientCommands.literal("test")
                .then(ClientCommands.literal("positional").executes(context -> 1))));
        dispatcher.register(ClientCommands.literal("vel").redirect(root));
        DungeonExtrasClient.registerCommands(dispatcher);

        var messages = new ArrayList<Component>();
        var source = (FabricClientCommandSource) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {FabricClientCommandSource.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("sendFeedback")) throw new AssertionError(method);
                    messages.add((Component) args[0]);
                    return null;
                });
        assertEquals(1, dispatcher.execute("vel test blaze", source));
        assertEquals(1, dispatcher.execute("vellum test blaze", source));
        assertEquals(1, dispatcher.execute("vel test positional", source));
        assertEquals(1, dispatcher.execute("vel test blaze", source));
        BlazeOverlapVisual.stopTesting();
        assertEquals(1, dispatcher.execute("vel test blaze", source));
        BlazeOverlapVisual.stopTesting();
        var enabled = Component.translatable("command.vellum_dungeon_extras.test.blaze.enabled");
        var disabled = Component.translatable("command.vellum_dungeon_extras.test.blaze.disabled");
        assertEquals(List.of(enabled, disabled, enabled, enabled), messages);
    }
}
