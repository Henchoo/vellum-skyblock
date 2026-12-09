package dev.celestia.client;

import com.mojang.brigadier.Command;
import dev.celestia.skyblockitems.SkyBlockReiReload;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

final class ReiReloadClient {
    private ReiReloadClient() {}

    static int reload(FabricClientCommandSource source) {
        if (!FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
            source.sendError(Component.translatable("command.celestia.reloadrei.missing"));
            return 0;
        }
        var client = source.getClient();
        var connection = client.getConnection();
        return SkyBlockReiReload.start(client, () -> client.getConnection() == connection,
                () -> client.player.getRecipeBook().getCollections().stream()
                        .flatMap(collection -> collection.getRecipes().stream()).toList(),
                source::sendFeedback, source::sendError) ? Command.SINGLE_SUCCESS : 0;
    }
}
