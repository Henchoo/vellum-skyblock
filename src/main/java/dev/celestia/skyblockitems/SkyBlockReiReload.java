package dev.celestia.skyblockitems;

import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import me.shedaniel.rei.impl.client.registry.display.DisplayRegistryImpl;
import me.shedaniel.rei.impl.common.plugins.ReloadManagerImpl;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SkyBlockReiReload {
    private static final Logger LOGGER = LoggerFactory.getLogger(SkyBlockReiReload.class);
    // Accessed on the client thread.
    private static boolean downloading;

    private SkyBlockReiReload() {}

    private static boolean reiBusy() {
        return ReloadManagerImpl.countRunningReloadTasks() > 0 || PluginManager.areAnyReloading();
    }

    public static boolean start(Executor client, BooleanSupplier connected,
                                Supplier<List<RecipeDisplayEntry>> recipeBook, Consumer<Component> feedback,
                                Consumer<Component> error) {
        if (downloading || reiBusy()) {
            error.accept(Component.translatable("command.celestia.reloadrei.busy"));
            return false;
        }
        downloading = true;
        feedback.accept(Component.translatable("command.celestia.reloadrei.downloading"));
        SkyBlockCatalogSource.downloadAsync().whenCompleteAsync((catalog, failure) -> {
            downloading = false;
            if (!connected.getAsBoolean()) {
                return;
            }
            if (failure != null) {
                LOGGER.warn("Could not refresh the SkyBlock item catalog from NEU", failure);
                error.accept(Component.translatable("command.celestia.reloadrei.failed"));
                return;
            }
            if (reiBusy()) {
                error.accept(Component.translatable("command.celestia.reloadrei.busy"));
                return;
            }
            SkyBlockCatalogSource.install(catalog);
            SkyBlockItemIcons.clearCache();
            // REI clears displays during reload. Replay server recipes once the display fillers are registered.
            var serverRecipes = recipeBook.get();
            if (!serverRecipes.isEmpty()) {
                var displays = (DisplayRegistryImpl) DisplayRegistry.getInstance();
                displays.addJob(() -> {
                    if (connected.getAsBoolean()) {
                        displays.addRecipes(serverRecipes);
                    }
                });
            }
            // A null stage runs both stages in order as a single REI reload.
            ReloadManagerImpl.reloadPlugins(null, () -> !connected.getAsBoolean());
            feedback.accept(Component.translatable("command.celestia.reloadrei.started"));
        }, client);
        return true;
    }
}
