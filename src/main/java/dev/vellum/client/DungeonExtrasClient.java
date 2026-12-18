package dev.vellum.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import dev.vellum.dungeonextras.blaze.BlazeOverlapVisual;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class DungeonExtrasClient implements ClientModInitializer {
    private static final Identifier COMMAND_PHASE = Identifier.fromNamespaceAndPath("vellum_dungeon_extras", "commands");

    @Override
    public void onInitializeClient() {
        // Register after Vellum creates the root and its /vel redirect.
        var commands = ClientCommandRegistrationCallback.EVENT;
        commands.addPhaseOrdering(Event.DEFAULT_PHASE, COMMAND_PHASE);
        commands.register(COMMAND_PHASE, (dispatcher, registry) -> registerCommands(dispatcher));
        ClientPlayConnectionEvents.DISCONNECT.register((connection, client) -> BlazeOverlapVisual.disconnect());
    }

    static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("vellum")
                .then(ClientCommands.literal("test").then(ClientCommands.literal("blaze").executes(context -> {
                    boolean enabled = BlazeOverlapVisual.toggleTesting();
                    context.getSource().sendFeedback(Component.translatable(enabled
                            ? "command.vellum_dungeon_extras.test.blaze.enabled"
                            : "command.vellum_dungeon_extras.test.blaze.disabled"));
                    return Command.SINGLE_SUCCESS;
                }))));
    }
}
