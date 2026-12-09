package dev.celestia.skyblockitems;

import dev.architectury.event.CompoundEventResult;
import dev.celestia.client.mixin.ContainerScreenInvoker;
import me.shedaniel.rei.api.client.registry.screen.FocusedStackProvider;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.celestia.skyblockitems.SkyBlockCatalog.Kind;
import dev.celestia.client.SkyBlockCraftingGuide;
import dev.celestia.client.SkyBlockRecipeMenu;
import dev.celestia.client.CelestiaKeybind;
import dev.celestia.settings.IntegerSettings;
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

public final class SkyBlockReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<RecipeDisplay> CRAFTING = CategoryIdentifier.of("celestia", "crafting");
    static final CategoryIdentifier<RecipeDisplay> FORGE = CategoryIdentifier.of("celestia", "forge");
    static final CategoryIdentifier<RecipeDisplay> KAT = CategoryIdentifier.of("celestia", "kat_upgrade");
    private static final CategoryIdentifier<RecipeDisplay> SHOP = CategoryIdentifier.of("celestia", "npc_shop");
    private static final CategoryIdentifier<RecipeDisplay> DROP = CategoryIdentifier.of("celestia", "mob_drop");
    static final Identifier RECIPE_ID = Identifier.fromNamespaceAndPath("celestia", "skyblock_recipe");
    private static final Codec<SkyBlockCatalog.MobDrop> MOB_DROP_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    SkyBlockEntry.INSTANCE.codec().fieldOf("item").forGetter(SkyBlockCatalog.MobDrop::item),
                    Codec.STRING.fieldOf("details").forGetter(SkyBlockCatalog.MobDrop::details)
            ).apply(instance, SkyBlockCatalog.MobDrop::new));
    private static final MapCodec<RecipeDisplay> RECIPE_CODEC = RecordCodecBuilder.<SkyBlockCatalog.Recipe>mapCodec(
            instance -> instance.group(
                    Codec.STRING.xmap(Kind::valueOf, Kind::name).fieldOf("kind").forGetter(SkyBlockCatalog.Recipe::kind),
                    SkyBlockEntry.INSTANCE.codec().listOf().fieldOf("inputs").forGetter(SkyBlockCatalog.Recipe::ingredients),
                    SkyBlockEntry.INSTANCE.codec().fieldOf("output").forGetter(SkyBlockCatalog.Recipe::output),
                    Codec.INT.fieldOf("duration").forGetter(SkyBlockCatalog.Recipe::durationSeconds),
                    Codec.STRING.fieldOf("requirement").forGetter(SkyBlockCatalog.Recipe::requirement),
                    Codec.STRING.optionalFieldOf("mob_model", "").forGetter(SkyBlockCatalog.Recipe::mobModel),
                    Codec.STRING.optionalFieldOf("mob_name", "").forGetter(SkyBlockCatalog.Recipe::mobName),
                    Codec.INT.optionalFieldOf("mob_level", 0).forGetter(SkyBlockCatalog.Recipe::mobLevel),
                    MOB_DROP_CODEC.listOf().optionalFieldOf("drops", List.of()).forGetter(SkyBlockCatalog.Recipe::drops)
            ).apply(instance, SkyBlockCatalog.Recipe::new)).xmap(RecipeDisplay::new, display -> display.recipe);
    static final DisplaySerializer<RecipeDisplay> RECIPE_SERIALIZER =
            DisplaySerializer.of(RECIPE_CODEC, ByteBufCodecs.fromCodecWithRegistries(RECIPE_CODEC.codec()));

    public SkyBlockReiPlugin() {
        SkyBlockCatalogSource.fetch();
    }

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
                    var slot = container.celestia$getHoveredSlot(mouse.x, mouse.y);
                    if (slot != null && slot.hasItem()) {
                        var id = SkyBlockItemIcons.customItemId(slot.getItem());
                        if (id.isPresent() && SkyBlockEntry.catalog().items().containsKey(id.get())) {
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
        registry.addEntries(SkyBlockEntry.catalog().items().keySet().stream()
                .map(id -> SkyBlockEntry.of(new SkyBlockCatalog.Ingredient(id, 1))).toList());
    }

    @Override
    public void registerCollapsibleEntries(CollapsibleEntryRegistry registry) {
        var config = new IntegerSettings<>(FabricLoader.getInstance().getConfigDir()
                .resolve("celestia-rei.properties"), Option.class);
        if (config.get(Option.COLLAPSE_ITEM_FAMILIES) == 0) {
            return;
        }
        SkyBlockCatalog catalog = SkyBlockEntry.catalog();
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
        registry.add(new RecipeCategory());
        registry.add(new SkyBlockForgeCategory());
        registry.add(new SkyBlockKatCategory());
        registry.add(new ShopCategory());
        registry.add(new MobDropCategory());
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        SkyBlockCatalog catalog = SkyBlockEntry.catalog();
        for (var recipe : catalog.recipes()) {
            registry.add(new RecipeDisplay(recipe));
        }
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        var craftable = SkyBlockEntry.catalog().recipes().stream().filter(recipe -> recipe.kind() == Kind.CRAFTING)
                .map(recipe -> recipe.output().id()).collect(java.util.stream.Collectors.toUnmodifiableSet());
        registry.register(context -> {
            if (!(context.getDisplay() instanceof RecipeDisplay display) || display.getOutputEntries().size() > 1
                    || display.recipe.kind() == Kind.KAT) {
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
                    && (CelestiaKeybind.CRAFTING_GUIDE.mapping().isDefault()
                            ? context.isStackedCrafting() : CelestiaKeybind.CRAFTING_GUIDE.held())) {
                if (context.isActuallyCrafting()) {
                    SkyBlockCraftingGuide.show(screen, SkyBlockEntry.catalog(), display.recipe.ingredients());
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
        final SkyBlockCatalog.Recipe recipe;

        private RecipeDisplay(SkyBlockCatalog.Recipe recipe) {
            super(recipe.ingredients().stream().map(RecipeDisplay::ingredient).toList(),
                    recipe.kind() == Kind.DROP
                            ? recipe.mobDrops().stream().map(drop -> ingredient(drop.item())).toList()
                            : List.of(ingredient(recipe.output())));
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
                case KAT -> KAT;
            };
        }

        @Override
        public DisplaySerializer<RecipeDisplay> getSerializer() {
            return RECIPE_SERIALIZER;
        }
    }

    private static Component sourceName(RecipeDisplay display) {
        var source = display.recipe.ingredients().getFirst().id();
        var item = SkyBlockEntry.catalog().items().get(source);
        return SkyBlockItemIcons.text(item == null ? source : item.name());
    }

    private static final class MobDropCategory implements DisplayCategory<RecipeDisplay> {
        private static final int GRID_X = 94;
        private static final int SLOT_SIZE = 18;
        private static final int ROWS = 3;

        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() { return DROP; }
        public Component getTitle() { return Component.literal("Mob Drops"); }
        public Renderer getIcon() { return EntryStacks.of(Items.IRON_SWORD); }
        public int getDisplayHeight() { return 80; }

        private int columns(RecipeDisplay display) {
            return Math.max(5, Math.ceilDiv(display.getOutputEntries().size(), ROWS));
        }

        public int getDisplayWidth(RecipeDisplay display) {
            return GRID_X + columns(display) * SLOT_SIZE + 7;
        }

        public List<Widget> setupDisplay(RecipeDisplay display, Rectangle bounds) {
            var widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            var name = display.recipe.mobName().isBlank() ? sourceName(display)
                    : SkyBlockItemIcons.text(display.recipe.mobName());
            if (display.recipe.mobLevel() > 0) {
                name = Component.translatable("screen.celestia.rei.mob_level", display.recipe.mobLevel(), name);
            }
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 5), name));
            var preview = MobDropPreview.create(display.recipe.mobModel(), bounds);
            if (preview != null) widgets.add(preview);
            widgets.add(Widgets.createSlot(new Point(bounds.x + 7, bounds.getCenterY() - 8)).markInput()
                    .entries(display.getInputEntries().getFirst()));

            var drops = display.recipe.mobDrops();
            int columns = columns(display);
            for (int i = 0; i < drops.size(); i++) {
                var drop = drops.get(i);
                var entry = SkyBlockEntry.of(drop.item()).tooltip(
                        drop.details().lines().<Component>map(SkyBlockItemIcons::text).toList());
                int x = bounds.x + GRID_X + i % columns * SLOT_SIZE;
                int y = bounds.y + 20 + i / columns * SLOT_SIZE;
                widgets.add(Widgets.createSlot(new Point(x, y)).markOutput().entry(entry));
            }
            return widgets;
        }
    }

    private static final class ShopCategory implements DisplayCategory<RecipeDisplay> {
        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() { return SHOP; }
        public Component getTitle() { return Component.literal("NPC Shop"); }
        public Renderer getIcon() { return EntryStacks.of(Items.EMERALD); }
        public int getDisplayWidth(RecipeDisplay display) {
            return Math.max(150, 76 + display.getInputEntries().size() * 32);
        }
        public List<Widget> setupDisplay(RecipeDisplay display, Rectangle bounds) {
            var widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 5), sourceName(display)));
            int y = bounds.getCenterY() - 5;
            for (int i = 0; i < display.getInputEntries().size(); i++) {
                int x = bounds.x + 7 + i * 32;
                var slot = Widgets.createSlot(new Point(x, y)).markInput();
                var cost = display.recipe.ingredients().get(i);
                if (i > 0 && (cost.count() > 1 || cost.id().equals("SKYBLOCK_COIN"))) {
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
            return widgets;
        }
    }

    private static final class RecipeCategory implements DisplayCategory<RecipeDisplay> {
        @Override
        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() {
            return CRAFTING;
        }

        @Override
        public Component getTitle() {
            return Component.literal("SkyBlock Crafting");
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(Items.CRAFTING_TABLE);
        }

        @Override
        public int getDisplayWidth(RecipeDisplay display) {
            return 150;
        }

        @Override
        public int getDisplayHeight() {
            return 76;
        }

        @Override
        public List<Widget> setupDisplay(RecipeDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int columns = 3;
            for (int index = 0; index < display.getInputEntries().size(); index++) {
                widgets.add(Widgets.createSlot(new Point(bounds.x + 9 + index % columns * 18,
                        bounds.y + 7 + index / columns * 18)).markInput().entries(display.getInputEntries().get(index)));
            }
            widgets.add(Widgets.createArrow(new Point(bounds.getMaxX() - 51, bounds.y + 26)));
            widgets.add(Widgets.createSlot(new Point(bounds.getMaxX() - 26, bounds.y + 25)).markOutput()
                    .entries(display.getOutputEntries().getFirst()));
            if (!display.recipe.requirement().isBlank()) {
                widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.getMaxY() - 12),
                        SkyBlockItemIcons.text(display.recipe.requirement())));
            }
            return widgets;
        }
    }
}
