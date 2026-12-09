package dev.celestia.skyblockitems;

import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.celestia.client.HeadlessScreenTest;
import dev.celestia.settings.SettingsScreen;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.RoughlyEnoughItemsCore;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.EntryTypeRegistry;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.impl.client.registry.display.DisplayRegistryImpl;
import me.shedaniel.rei.impl.common.plugins.ReloadManagerImpl;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OptionalPluginsTest extends HeadlessScreenTest {
    private ClassLoader previousLoader;

    @Test
    void forgeUsesTheReiRecipeBackgroundWithoutACustomFill() throws Exception {
        Class.forName(RoughlyEnoughItemsCore.class.getName());
        plugin("rei_common", REICommonPlugin.class).registerEntryTypes(EntryTypeRegistry.getInstance());
        var input = new SkyBlockCatalog.Ingredient("ENCHANTED_MITHRIL", 160);
        var output = new SkyBlockCatalog.Ingredient("REFINED_MITHRIL", 1);
        var recipe = new SkyBlockCatalog.Recipe(SkyBlockCatalog.Kind.FORGE, List.of(input), output, 0, "");
        var catalog = new SkyBlockCatalog(Map.of(), Map.of(), List.of(recipe), Map.of());
        try (var source = mockStatic(SkyBlockCatalogSource.class);
             var widgets = mockStatic(Widgets.class, CALLS_REAL_METHODS)) {
            source.when(SkyBlockCatalogSource::fetch).thenReturn(CompletableFuture.completedFuture(catalog));
            var registry = mock(DisplayRegistry.class);
            plugin("rei_client", REIClientPlugin.class).registerDisplays(registry);
            var display = ArgumentCaptor.forClass(SkyBlockReiPlugin.RecipeDisplay.class);
            verify(registry).add(display.capture());

            var forge = new SkyBlockForgeCategory();
            var bounds = new Rectangle(0, 0, forge.getDisplayWidth(display.getValue()), forge.getDisplayHeight());
            forge.setupDisplay(display.getValue(), bounds);
            widgets.verify(() -> Widgets.createRecipeBase(bounds));
            widgets.verify(() -> Widgets.createDrawableWidget(any()), never());
        }
    }

    @Test
    void forgeCentersOneMaterialAndKeepsLargerRecipesReadable() {
        assertEquals(new Point(42, 39), SkyBlockForgeCategory.inputPosition(1, 0, 50));
        for (int count : List.of(2, 8, 9, 16)) {
            int width = Math.max(162, 82 + (count + 2) / 3 * 20);
            var slots = new ArrayList<Point>();
            for (int index = 0; index < count; index++) {
                var slot = SkyBlockForgeCategory.inputPosition(count, index, (width - 62) / 2);
                assertTrue(slot.x >= 5 && slot.x + 16 <= width - 62);
                assertTrue(slot.y >= 5 && slot.y + 16 <= 89);
                assertTrue(slots.stream().noneMatch(other ->
                        Math.abs(slot.x - other.x) < 18 && Math.abs(slot.y - other.y) < 18));
                slots.add(slot);
            }
        }
    }

    @BeforeEach
    void useModClassLoaderForServiceProviders() {
        var thread = Thread.currentThread();
        previousLoader = thread.getContextClassLoader();
        thread.setContextClassLoader(getClass().getClassLoader());
    }

    @AfterEach
    void restoreContextLoader() {
        Thread.currentThread().setContextClassLoader(previousLoader);
    }

    @Test
    void modMenuOpensCelestiaSettings() {
        var menu = plugin("modmenu", ModMenuApi.class);
        assertInstanceOf(SettingsScreen.class, menu.getModConfigScreenFactory().create(null));
    }

    @Test
    void reiRegistersTheSkyBlockItemAndItsRecipe() throws Exception {
        // REI binds its API providers in this initializer before asking plugins to register.
        Class.forName(RoughlyEnoughItemsCore.class.getName());
        var item = new SkyBlockCatalog.Item("TEST_ITEM", "minecraft:stick", 0, "Test item", List.of(), "");
        var ingredient = new SkyBlockCatalog.Ingredient(item.id(), 1);
        var recipe = new SkyBlockCatalog.Recipe(SkyBlockCatalog.Kind.CRAFTING, List.of(ingredient), ingredient, 0, "");
        var catalog = new SkyBlockCatalog(Map.of(item.id(), item), Map.of(), List.of(recipe), Map.of());
        try (var source = mockStatic(SkyBlockCatalogSource.class)) {
            source.when(SkyBlockCatalogSource::fetch).thenReturn(CompletableFuture.completedFuture(catalog));
            var common = plugin("rei_common", REICommonPlugin.class);
            var types = EntryTypeRegistry.getInstance();
            common.registerEntryTypes(types);
            assertSame(SkyBlockEntry.INSTANCE, types.get(SkyBlockEntry.ID));
            common.registerDisplaySerializer(DisplaySerializerRegistry.getInstance());

            var clientPlugin = plugin("rei_client", REIClientPlugin.class);
            var entries = mock(EntryRegistry.class);
            clientPlugin.registerEntries(entries);
            verify(entries).addEntries(argThat((Collection<? extends EntryStack<?>> stacks) ->
                    stacks.stream().map(EntryStack::getValue).toList().equals(List.of(ingredient))));
            var displays = mock(DisplayRegistry.class);
            clientPlugin.registerDisplays(displays);
            verify(displays).add(argThat((SkyBlockReiPlugin.RecipeDisplay display) ->
                    display.getCategoryIdentifier().toString().equals("celestia:crafting")
                            && display.getOutputEntries().getFirst().getFirst().getValue().equals(ingredient)));
        }
    }

    private static <T> T plugin(String key, Class<T> type) {
        return FabricLoader.getInstance().getEntrypointContainers(key, type).stream()
                .filter(container -> container.getProvider().getMetadata().getId().equals("celestia"))
                .findFirst().orElseThrow().getEntrypoint();
    }

    @Test
    void reiRegistersKatAsAUseOfTheHeldPetAndARecipeForTheUpgradedPet() throws Exception {
        Class.forName(RoughlyEnoughItemsCore.class.getName());
        plugin("rei_common", REICommonPlugin.class).registerEntryTypes(EntryTypeRegistry.getInstance());
        var tag = new CompoundTag();
        tag.putString("id", "PET");
        tag.putString("petInfo", """
                {"type":"BLUE_WHALE","tier":"EPIC","exp":1234}
                """);
        var pet = mock(ItemStack.class);
        when(pet.get(DataComponents.CUSTOM_DATA)).thenReturn(CustomData.of(tag));
        var epic = new SkyBlockCatalog.Ingredient("BLUE_WHALE;3", 1);
        var legendary = new SkyBlockCatalog.Ingredient("BLUE_WHALE;4", 1);
        var materials = new SkyBlockCatalog.Ingredient("ENCHANTED_COOKED_FISH", 8);
        var coins = new SkyBlockCatalog.Ingredient("SKYBLOCK_COIN", 9000000);
        var recipe = new SkyBlockCatalog.Recipe(SkyBlockCatalog.Kind.KAT,
                List.of(epic, materials, coins), legendary, 1036800, "");
        var catalog = new SkyBlockCatalog(Map.of(), Map.of(), List.of(recipe), Map.of());
        assertEquals(epic.id(), SkyBlockItemIcons.customItemId(pet).orElseThrow());
        try (var source = mockStatic(SkyBlockCatalogSource.class)) {
            source.when(SkyBlockCatalogSource::fetch).thenReturn(CompletableFuture.completedFuture(catalog));
            var client = plugin("rei_client", REIClientPlugin.class);
            var categories = mock(CategoryRegistry.class);
            client.registerCategories(categories);
            verify(categories).add(isA(SkyBlockKatCategory.class));
            var registry = mock(DisplayRegistry.class);
            client.registerDisplays(registry);
            var displays = ArgumentCaptor.forClass(SkyBlockReiPlugin.RecipeDisplay.class);
            verify(registry).add(displays.capture());
            var display = displays.getValue();
            assertEquals(SkyBlockReiPlugin.KAT, display.getCategoryIdentifier());
            assertEquals(recipe.ingredients(), display.getInputEntries().stream()
                    .map(entries -> entries.getFirst().getValue()).toList());
            assertEquals(legendary, display.getOutputEntries().getFirst().getFirst().getValue());
        }
    }

    @Test
    void reiRegistersOneDisplayPerMobFormWithEveryDropAsAnOutput() throws Exception {
        Class.forName(RoughlyEnoughItemsCore.class.getName());
        plugin("rei_common", REICommonPlugin.class).registerEntryTypes(EntryTypeRegistry.getInstance());
        var mob = new SkyBlockCatalog.Ingredient("SPHINX_MONSTER", 1);
        var claws = new SkyBlockCatalog.Ingredient("ANCIENT_CLAW", 16);
        var food = new SkyBlockCatalog.Ingredient("BRAIN_FOOD", 1);
        var tables = List.of(
                new SkyBlockCatalog.Recipe(SkyBlockCatalog.Kind.DROP, List.of(mob), claws, 0, "", "",
                        "Exalted Sphinx", 315, List.of(new SkyBlockCatalog.MobDrop(claws, "Drop chance: 100%"),
                        new SkyBlockCatalog.MobDrop(food, "Drop chance: 0.5%"))),
                new SkyBlockCatalog.Recipe(SkyBlockCatalog.Kind.DROP, List.of(mob), claws, 0, "", "",
                        "Empyrean Sphinx", 349, List.of(new SkyBlockCatalog.MobDrop(claws, "Drop chance: 100%"),
                        new SkyBlockCatalog.MobDrop(food, "Drop chance: 1%"))));
        var catalog = new SkyBlockCatalog(Map.of(), Map.of(), tables, Map.of());
        try (var source = mockStatic(SkyBlockCatalogSource.class)) {
            source.when(SkyBlockCatalogSource::fetch).thenReturn(CompletableFuture.completedFuture(catalog));
            var registry = mock(DisplayRegistry.class);
            plugin("rei_client", REIClientPlugin.class).registerDisplays(registry);
            var displays = ArgumentCaptor.forClass(SkyBlockReiPlugin.RecipeDisplay.class);
            verify(registry, times(2)).add(displays.capture());
            assertEquals(tables, displays.getAllValues().stream().map(display -> display.recipe).toList());
            for (var display : displays.getAllValues()) {
                assertEquals("celestia:mob_drop", display.getCategoryIdentifier().toString());
                assertEquals(List.of(claws, food), display.getOutputEntries().stream()
                        .map(entries -> entries.getFirst().getValue()).toList());
            }
        }
    }

    @Test
    void reiReloadKeepsCurrentDataOnFailureAndCanBeRetried() throws Exception {
        Class.forName(RoughlyEnoughItemsCore.class.getName());
        var failed = new CompletableFuture<SkyBlockCatalog>();
        var retry = new CompletableFuture<SkyBlockCatalog>();
        var refreshed = new SkyBlockCatalog(Map.of(), Map.of(), List.of(), Map.of());
        var feedback = new ArrayList<Component>();
        var errors = new ArrayList<Component>();
        var serverRecipes = List.of(mock(RecipeDisplayEntry.class));
        var displays = mock(DisplayRegistryImpl.class);
        try (var source = mockStatic(SkyBlockCatalogSource.class);
             var displayRegistry = mockStatic(DisplayRegistry.class);
             var reload = mockStatic(ReloadManagerImpl.class)) {
            source.when(SkyBlockCatalogSource::downloadAsync).thenReturn(failed, retry);
            displayRegistry.when(DisplayRegistry::getInstance).thenReturn(displays);
            assertTrue(SkyBlockReiReload.start(Runnable::run, () -> true, () -> serverRecipes, feedback::add, errors::add));
            assertFalse(SkyBlockReiReload.start(Runnable::run, () -> true, () -> serverRecipes, feedback::add, errors::add));
            failed.completeExceptionally(new IOException("offline"));
            source.verify(() -> SkyBlockCatalogSource.install(any()), never());
            reload.verify(() -> ReloadManagerImpl.reloadPlugins(any(), any()), never());
            verifyNoInteractions(displays);
            assertEquals(List.of(Component.translatable("command.celestia.reloadrei.busy"),
                    Component.translatable("command.celestia.reloadrei.failed")), errors);

            assertTrue(SkyBlockReiReload.start(Runnable::run, () -> true, () -> serverRecipes, feedback::add, errors::add));
            reload.when(() -> ReloadManagerImpl.reloadPlugins(isNull(), any())).thenAnswer(call -> {
                source.verify(() -> SkyBlockCatalogSource.install(refreshed));
                var job = ArgumentCaptor.forClass(Runnable.class);
                verify(displays).addJob(job.capture());
                job.getValue().run();
                return null;
            });
            retry.complete(refreshed);
            reload.verify(() -> ReloadManagerImpl.reloadPlugins(isNull(), any()));
            verify(displays).addRecipes(serverRecipes);
            assertEquals(Component.translatable("command.celestia.reloadrei.started"), feedback.getLast());
        }
    }
}
