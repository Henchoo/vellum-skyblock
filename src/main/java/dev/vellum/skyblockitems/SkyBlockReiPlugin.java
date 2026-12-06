package dev.vellum.skyblockitems;

import dev.architectury.event.CompoundEventResult;
import dev.vellum.client.mixin.ContainerScreenInvoker;
import me.shedaniel.rei.api.client.registry.screen.FocusedStackProvider;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.vellum.skyblockitems.SkyBlockCatalog.Kind;
import dev.vellum.client.SkyBlockCraftingGuide;
import dev.vellum.client.SkyBlockRecipeMenu;
import dev.vellum.client.VellumKeybind;
import dev.vellum.settings.IntegerSettings;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.CollapsibleEntryRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class SkyBlockReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<RecipeDisplay> CRAFTING = CategoryIdentifier.of("vellum", "crafting");
    private static final CategoryIdentifier<RecipeDisplay> FORGE = CategoryIdentifier.of("vellum", "forge");
    private static final CategoryIdentifier<RecipeDisplay> SHOP = CategoryIdentifier.of("vellum", "npc_shop");
    private static final CategoryIdentifier<RecipeDisplay> DROP = CategoryIdentifier.of("vellum", "mob_drop");
    static final Identifier RECIPE_ID = Identifier.fromNamespaceAndPath("vellum", "skyblock_recipe");
    private static final MapCodec<RecipeDisplay> RECIPE_CODEC = RecordCodecBuilder.<SkyBlockCatalog.Recipe>mapCodec(
            instance -> instance.group(
                    Codec.STRING.xmap(Kind::valueOf, Kind::name).fieldOf("kind").forGetter(SkyBlockCatalog.Recipe::kind),
                    SkyBlockEntry.INSTANCE.codec().listOf().fieldOf("inputs").forGetter(SkyBlockCatalog.Recipe::ingredients),
                    SkyBlockEntry.INSTANCE.codec().fieldOf("output").forGetter(SkyBlockCatalog.Recipe::output),
                    Codec.INT.fieldOf("duration").forGetter(SkyBlockCatalog.Recipe::durationSeconds),
                    Codec.STRING.fieldOf("requirement").forGetter(SkyBlockCatalog.Recipe::requirement)
            ).apply(instance, SkyBlockCatalog.Recipe::new)).xmap(RecipeDisplay::new, display -> display.recipe);
    static final DisplaySerializer<RecipeDisplay> RECIPE_SERIALIZER =
            DisplaySerializer.of(RECIPE_CODEC, ByteBufCodecs.fromCodecWithRegistries(RECIPE_CODEC.codec()));

    private final CompletableFuture<SkyBlockCatalog> catalog = SkyBlockCatalogSource.fetch();

    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerFocusedStack(new FocusedStackProvider() {
            @Override
            public double getPriority() {
                return 1; // Resolve SkyBlock IDs before REI's vanilla slot lookup.
            }

            @Override
            public CompoundEventResult<EntryStack<?>> provide(Screen screen, Point mouse) {
                if (screen instanceof ContainerScreenInvoker container) {
                    var slot = container.vellum$getHoveredSlot(mouse.x, mouse.y);
                    if (slot != null && slot.hasItem()) {
                        var id = SkyBlockItemIcons.customItemId(slot.getItem());
                        if (id.isPresent() && catalog.join().items().containsKey(id.get())) {
                            return CompoundEventResult.interruptTrue(SkyBlockEntry.of(
                                    new SkyBlockCatalog.Ingredient(id.get(), 1)));
                        }
                    }
                }
                return CompoundEventResult.pass();
            }
        });
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        registry.addEntries(catalog.join().items().keySet().stream()
                .map(id -> SkyBlockEntry.of(new SkyBlockCatalog.Ingredient(id, 1))).toList());
    }

    @Override
    public void registerCollapsibleEntries(CollapsibleEntryRegistry registry) {
        var config = new IntegerSettings<>(FabricLoader.getInstance().getConfigDir()
                .resolve("vellum-rei.properties"), Option.class);
        if (config.get(Option.COLLAPSE_ITEM_FAMILIES) == 0) {
            return;
        }
        SkyBlockCatalog catalog = this.catalog.join();
        catalog.families().forEach((parent, children) -> {
            var item = catalog.items().get(parent);
            if (item == null) {
                return;
            }
            var entries = new ArrayList<>(children.stream().filter(catalog.items()::containsKey)
                    .map(id -> SkyBlockEntry.of(new SkyBlockCatalog.Ingredient(id, 1))).toList());
            if (!entries.isEmpty()) {
                var root = SkyBlockEntry.of(new SkyBlockCatalog.Ingredient(parent, 1));
                entries.addFirst(root);
                registry.group(root.getIdentifier(), SkyBlockItemIcons.text(item.name()), entries);
            }
        });
    }

    private enum Option implements IntegerSettings.Option {
        COLLAPSE_ITEM_FAMILIES;

        @Override
        public int min() { return 0; }

        @Override
        public int max() { return 1; }

        @Override
        public int defaultValue() { return 0; }
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new RecipeCategory(false));
        registry.add(new RecipeCategory(true));
        registry.add(new AcquisitionCategory(Kind.SHOP));
        registry.add(new AcquisitionCategory(Kind.DROP));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        SkyBlockCatalog catalog = this.catalog.join();
        for (var recipe : catalog.recipes()) {
            registry.add(new RecipeDisplay(recipe));
        }
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        var craftable = catalog.join().recipes().stream().filter(recipe -> recipe.kind() == Kind.CRAFTING)
                .map(recipe -> recipe.output().id()).collect(java.util.stream.Collectors.toUnmodifiableSet());
        registry.register(context -> {
            if (!(context.getDisplay() instanceof RecipeDisplay display)) {
                return TransferHandler.Result.createNotApplicable();
            }
            var output = display.recipe.output().id();
            if (!craftable.contains(output)) {
                return TransferHandler.Result.createFailed(Component.literal("This item has no cataloged crafting recipe"));
            }
            if (!SkyBlockRecipeMenu.available()) {
                return TransferHandler.Result.createFailed(Component.literal("Open this recipe on Hypixel SkyBlock"));
            }
            if (display.recipe.kind() == Kind.CRAFTING
                    && context.getContainerScreen() instanceof ContainerScreen screen
                    && SkyBlockCraftingGuide.isCraftingGrid(screen)
                    && (VellumKeybind.CRAFTING_GUIDE.mapping().isDefault()
                            ? context.isStackedCrafting() : VellumKeybind.CRAFTING_GUIDE.held())) {
                if (context.isActuallyCrafting()) {
                    SkyBlockCraftingGuide.show(screen, catalog.join(), display.recipe.ingredients());
                }
                return TransferHandler.Result.createSuccessful().blocksFurtherHandling()
                        .tooltip(Component.literal("Show crafting guide"));
            }
            if (context.isActuallyCrafting()) SkyBlockRecipeMenu.open(output);
            return TransferHandler.Result.createSuccessful().blocksFurtherHandling()
                    .tooltip(Component.literal("Open SkyBlock recipe"));
        });
    }

    static final class RecipeDisplay extends BasicDisplay {
        private final SkyBlockCatalog.Recipe recipe;

        private RecipeDisplay(SkyBlockCatalog.Recipe recipe) {
            super(recipe.ingredients().stream().map(RecipeDisplay::ingredient).toList(),
                    List.of(ingredient(recipe.output())));
            this.recipe = recipe;
        }

        private static EntryIngredient ingredient(SkyBlockCatalog.Ingredient ingredient) {
            return ingredient.count() == 0 ? EntryIngredient.empty() : EntryIngredient.of(SkyBlockEntry.of(ingredient));
        }

        @Override
        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() {
            return switch (recipe.kind()) {
                case FORGE -> FORGE;
                case CRAFTING -> CRAFTING;
                case SHOP -> SHOP;
                case DROP -> DROP;
            };
        }

        @Override
        public DisplaySerializer<RecipeDisplay> getSerializer() {
            return RECIPE_SERIALIZER;
        }
    }

    private record AcquisitionCategory(Kind kind) implements DisplayCategory<RecipeDisplay> {
        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() { return kind == Kind.SHOP ? SHOP : DROP; }
        public Component getTitle() { return Component.literal(kind == Kind.SHOP ? "NPC Shop" : "Mob Drops"); }
        public Renderer getIcon() { return EntryStacks.of(kind == Kind.SHOP ? Items.EMERALD : Items.IRON_SWORD); }
        public int getDisplayWidth(RecipeDisplay display) {
            return Math.max(150, 76 + display.getInputEntries().size() * slotSpacing());
        }
        private int slotSpacing() {
            return kind == Kind.SHOP ? 32 : 18;
        }
        public List<Widget> setupDisplay(RecipeDisplay display, Rectangle bounds) {
            var widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            var source = display.recipe.ingredients().getFirst();
            var item = SkyBlockEntry.catalog().items().get(source.id());
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 5),
                    SkyBlockItemIcons.text(item == null ? source.id() : item.name())));
            int y = bounds.getCenterY() - (kind == Kind.SHOP ? 5 : 0);
            for (int i = 0; i < display.getInputEntries().size(); i++) {
                int x = bounds.x + 7 + i * slotSpacing();
                var slot = Widgets.createSlot(new Point(x, y)).markInput();
                var cost = display.recipe.ingredients().get(i);
                if (kind == Kind.SHOP && i > 0 && (cost.count() > 1 || cost.id().equals("SKYBLOCK_COIN"))) {
                    slot.entry(SkyBlockEntry.shopCost(cost));
                    widgets.add(Widgets.createLabel(new Point(x + 8, y + 19),
                            Component.literal(SkyBlockItemIcons.compactPrice(cost.count()))).centered());
                } else {
                    slot.entries(display.getInputEntries().get(i));
                }
                widgets.add(slot);
            }
            widgets.add(Widgets.createArrow(new Point(bounds.getMaxX() - 54, y)));
            var result = Widgets.createSlot(new Point(bounds.getMaxX() - 25, y)).markOutput()
                    .entries(display.getOutputEntries().getFirst());
            widgets.add(result);
            if (!display.recipe.requirement().isEmpty()) {
                widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 16),
                        Component.literal("Drop details")).tooltip(display.recipe.requirement().lines()
                                .map(SkyBlockItemIcons::text).toArray(Component[]::new)));
            }
            return widgets;
        }
    }

    private record RecipeCategory(boolean forge) implements DisplayCategory<RecipeDisplay> {
        @Override
        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() {
            return forge ? FORGE : CRAFTING;
        }

        @Override
        public Component getTitle() {
            return Component.literal(forge ? "SkyBlock Forge" : "SkyBlock Crafting");
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(forge ? Items.ANVIL : Items.CRAFTING_TABLE);
        }

        @Override
        public int getDisplayWidth(RecipeDisplay display) {
            int columns = forge ? Math.max(5, (display.getInputEntries().size() + 2) / 3) : 3;
            return Math.max(150, 60 + columns * 18);
        }

        @Override
        public int getDisplayHeight() {
            return forge ? 94 : 76;
        }

        @Override
        public List<Widget> setupDisplay(RecipeDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int columns = forge ? 5 : 3;
            if (forge && display.getInputEntries().size() > 15) {
                columns = (display.getInputEntries().size() + 2) / 3;
            }
            for (int index = 0; index < display.getInputEntries().size(); index++) {
                widgets.add(Widgets.createSlot(new Point(bounds.x + 9 + index % columns * 18,
                        bounds.y + 7 + index / columns * 18)).markInput().entries(display.getInputEntries().get(index)));
            }
            widgets.add(Widgets.createArrow(new Point(bounds.getMaxX() - 51, bounds.y + 26)));
            widgets.add(Widgets.createSlot(new Point(bounds.getMaxX() - 26, bounds.y + 25)).markOutput()
                    .entries(display.getOutputEntries().getFirst()));
            if (forge && display.recipe.durationSeconds() > 0) {
                var duration = java.time.Duration.ofSeconds(display.recipe.durationSeconds());
                String time = duration.toString().substring(2).toLowerCase(java.util.Locale.ROOT);
                widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 65),
                        Component.literal("Duration " + time)));
            }
            if (!display.recipe.requirement().isBlank()) {
                widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.getMaxY() - 12),
                        SkyBlockItemIcons.text(display.recipe.requirement())));
            }
            return widgets;
        }
    }
}
