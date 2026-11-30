package dev.skyblockcompanion.skyblockitems;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.entry.renderer.EntryRenderer;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.TooltipContext;
import me.shedaniel.rei.api.common.entry.EntrySerializer;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.comparison.ComparisonContext;
import me.shedaniel.rei.api.common.entry.type.EntryDefinition;
import me.shedaniel.rei.api.common.entry.type.EntryType;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

import java.util.Locale;
import java.util.stream.Stream;

final class SkyBlockEntry implements EntryDefinition<SkyBlockCatalog.Ingredient>, EntrySerializer<SkyBlockCatalog.Ingredient> {
    static final SkyBlockEntry INSTANCE = new SkyBlockEntry();
    static final Identifier ID = Identifier.fromNamespaceAndPath("skyblock_companion", "skyblock_item");
    static final EntryType<SkyBlockCatalog.Ingredient> TYPE = EntryType.deferred(ID);
    private static final Codec<SkyBlockCatalog.Ingredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(SkyBlockCatalog.Ingredient::id),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("count").forGetter(SkyBlockCatalog.Ingredient::count)
    ).apply(instance, SkyBlockCatalog.Ingredient::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, SkyBlockCatalog.Ingredient> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SkyBlockCatalog.Ingredient::id,
                    ByteBufCodecs.VAR_INT, SkyBlockCatalog.Ingredient::count, SkyBlockCatalog.Ingredient::new);

    static SkyBlockCatalog catalog() {
        return SkyBlockCatalogSource.fetch().join();
    }

    static EntryStack<SkyBlockCatalog.Ingredient> of(SkyBlockCatalog.Ingredient value) {
        return EntryStack.of(TYPE, value);
    }

    @Override
    public Class<SkyBlockCatalog.Ingredient> getValueType() { return SkyBlockCatalog.Ingredient.class; }

    @Override
    public EntryType<SkyBlockCatalog.Ingredient> getType() { return TYPE; }

    @Override
    public EntryRenderer<SkyBlockCatalog.Ingredient> getRenderer() { return RENDERER; }

    @Override
    public Identifier getIdentifier(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value) {
        return Identifier.fromNamespaceAndPath("skyblock_companion",
                value.id().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._/-]", "_"));
    }

    @Override
    public boolean isEmpty(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value) {
        return value.count() <= 0 || value.id().isEmpty();
    }

    @Override
    public SkyBlockCatalog.Ingredient copy(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value) {
        return value;
    }

    @Override
    public SkyBlockCatalog.Ingredient normalize(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value) {
        return new SkyBlockCatalog.Ingredient(value.id(), 1);
    }

    @Override
    public SkyBlockCatalog.Ingredient wildcard(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value) {
        return normalize(entry, value);
    }

    @Override
    public SkyBlockCatalog.Ingredient add(SkyBlockCatalog.Ingredient first, SkyBlockCatalog.Ingredient second) {
        return new SkyBlockCatalog.Ingredient(first.id(), first.count() + second.count());
    }

    @Override
    public long hash(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value, ComparisonContext context) {
        return value.id().hashCode();
    }

    @Override
    public boolean equals(SkyBlockCatalog.Ingredient first, SkyBlockCatalog.Ingredient second, ComparisonContext context) {
        return first.id().equals(second.id());
    }

    @Override
    public EntrySerializer<SkyBlockCatalog.Ingredient> getSerializer() { return this; }

    @Override
    public Codec<SkyBlockCatalog.Ingredient> codec() { return CODEC; }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, SkyBlockCatalog.Ingredient> streamCodec() { return STREAM_CODEC; }

    @Override
    public Component asFormattedText(EntryStack<SkyBlockCatalog.Ingredient> entry, SkyBlockCatalog.Ingredient value) {
        var item = catalog().items().get(value.id());
        if (item == null && value.id().equals("SKYBLOCK_COIN")) return SkyBlockItemIcons.coinPrice(value.count());
        return item == null ? Component.literal(value.id()) : SkyBlockItemIcons.text(item.name());
    }

    @Override
    public Stream<? extends TagKey<?>> getTagsFor(EntryStack<SkyBlockCatalog.Ingredient> entry,
                                                   SkyBlockCatalog.Ingredient value) {
        return Stream.empty();
    }

    private static final EntryRenderer<SkyBlockCatalog.Ingredient> RENDERER = new IconRenderer(false);
    private static final EntryRenderer<SkyBlockCatalog.Ingredient> SHOP_COST_RENDERER = new IconRenderer(true);

    static EntryStack<SkyBlockCatalog.Ingredient> shopCost(SkyBlockCatalog.Ingredient cost) {
        return of(cost).setting(EntryStack.Settings.RENDERER, ignored -> SHOP_COST_RENDERER);
    }

    private record IconRenderer(boolean priceBelowSlot) implements EntryRenderer<SkyBlockCatalog.Ingredient> {
        @Override
        public void render(EntryStack<SkyBlockCatalog.Ingredient> entry, GuiGraphics graphics, Rectangle bounds,
                           int mouseX, int mouseY, float delta) {
            var icon = SkyBlockItemIcons.icon(catalog(), entry.getValue());
            EntryStacks.of(priceBelowSlot && icon.getCount() != 1 ? icon.copyWithCount(1) : icon)
                    .render(graphics, bounds, mouseX, mouseY, delta);
            if (!priceBelowSlot && entry.getValue().id().equals("SKYBLOCK_COIN")) {
                String price = SkyBlockItemIcons.compactPrice(entry.getValue().count());
                var font = net.minecraft.client.Minecraft.getInstance().font;
                float scale = Math.min(0.75f, (float) bounds.width / font.width(price));
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(bounds.getCenterX(), bounds.getMaxY());
                pose.scale(scale, scale);
                graphics.drawString(font, price, -font.width(price) / 2, -font.lineHeight, 0xFFFFFFFF, true);
                pose.popMatrix();
            }
        }

        @Override
        public Tooltip getTooltip(EntryStack<SkyBlockCatalog.Ingredient> entry, TooltipContext context) {
            return EntryStacks.of(SkyBlockItemIcons.icon(catalog(), entry.getValue())).getTooltip(context, false);
        }
    }
}
