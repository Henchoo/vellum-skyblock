package dev.celestia.skyblockitems;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SkyBlockItemIcons {
    private static final Map<String, ItemStack> ICONS = new ConcurrentHashMap<>();
    private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
            "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};

    private SkyBlockItemIcons() {}

    static void clearCache() {
        ICONS.clear();
    }

    public static ItemStack icon(SkyBlockCatalog catalog, SkyBlockCatalog.Ingredient ingredient) {
        if (ingredient.id().equals("SKYBLOCK_COIN") && !catalog.items().containsKey(ingredient.id())) {
            var coins = new ItemStack(Items.GOLD_NUGGET);
            coins.set(DataComponents.CUSTOM_NAME, coinPrice(ingredient.count()));
            return coins;
        }
        ItemStack base = ICONS.computeIfAbsent(ingredient.id(), id -> create(catalog, id));
        return ingredient.count() == 1 ? base : base.copyWithCount(ingredient.count());
    }

    static String compactPrice(int amount) {
        var format = java.text.NumberFormat.getCompactNumberInstance(Locale.US, java.text.NumberFormat.Style.SHORT);
        format.setMaximumFractionDigits(1);
        return format.format(amount).toLowerCase(Locale.ROOT);
    }

    static Component coinPrice(int amount) {
        return Component.literal(String.format(Locale.US, "%,d %s", amount, amount == 1 ? "Coin" : "Coins"))
                .withStyle(ChatFormatting.GOLD);
    }

    public static Optional<String> customItemId(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return Optional.empty();
        }
        CompoundTag tag = data.copyTag();
        var attributes = tag.getCompound("ExtraAttributes");
        var id = tag.getString("id").or(() -> attributes.flatMap(inner -> inner.getString("id")));
        if (id.filter("PET"::equals).isPresent()) {
            return tag.getString("petInfo").or(() -> attributes.flatMap(inner -> inner.getString("petInfo")))
                    .flatMap(SkyBlockCatalog::petItemId).or(() -> id);
        }
        return id;
    }

    private static ItemStack create(SkyBlockCatalog catalog, String id) {
        SkyBlockCatalog.Item item = catalog.items().get(id);
        ItemStack stack = createIcon(catalog.itemOverlays().get(id), item, id);
        stack.set(DataComponents.CUSTOM_NAME, item == null ? Component.literal(id) : text(item.name()));
        // Overlay stacks can carry lore from a menu such as the Museum.
        if (item != null && !item.lore().isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(item.lore().stream().<Component>map(SkyBlockItemIcons::text).toList()));
        }
        return stack;
    }

    private static ItemStack createIcon(String overlay, SkyBlockCatalog.Item item, String id) {
        if (overlay != null) {
            try {
                CompoundTag tag = TagParser.parseCompoundFully(overlay);
                var modern = ItemStack.CODEC.parse(NbtOps.INSTANCE, tag).result();
                if (modern.isPresent() && !modern.get().isEmpty()) {
                    var stack = modern.get();
                    Identifier model = stack.get(DataComponents.ITEM_MODEL);
                    if (model != null && !hasModel(model)) {
                        stack.remove(DataComponents.ITEM_MODEL);
                    }
                    return stack.copyWithCount(1);
                }
            } catch (CommandSyntaxException ignored) {
                // Fall back to the base record if the overlay is malformed.
            }
        }
        if (item == null) {
            return new ItemStack(Items.PAPER);
        }
        Identifier material = Identifier.tryParse(modernMaterial(item.material(), item.damage()));
        var baseItem = material == null ? Items.PAPER : BuiltInRegistries.ITEM.getOptional(material).orElse(Items.PAPER);
        ItemStack stack = new ItemStack(baseItem == Items.AIR ? Items.PAPER : baseItem);
        try {
            CompoundTag tag = TagParser.parseCompoundFully(item.nbt());
            tag.getString("ItemModel").map(Identifier::tryParse).filter(SkyBlockItemIcons::hasModel)
                    .ifPresent(model -> stack.set(DataComponents.ITEM_MODEL, model));
            if (stack.is(Items.PLAYER_HEAD)) {
                applyHeadTexture(tag, stack, id);
            }
        } catch (CommandSyntaxException ignored) {
            // Older catalog records can use SNBT variants the current client does not read.
        }
        return stack;
    }

    private static boolean hasModel(Identifier model) {
        return Minecraft.getInstance().getResourceManager().getResource(model.withPrefix("items/").withSuffix(".json"))
                .isPresent();
    }

    private static void applyHeadTexture(CompoundTag tag, ItemStack stack, String id) {
        var textures = tag.getCompoundOrEmpty("SkullOwner").getCompoundOrEmpty("Properties").getListOrEmpty("textures");
        if (!textures.isEmpty() && textures.getFirst() instanceof CompoundTag texture) {
            texture.getString("Value").ifPresent(value -> {
                UUID profileId = UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
                Property property = new Property("textures", value, texture.getString("Signature").orElse(null));
                var properties = new PropertyMap(ImmutableMultimap.of("textures", property));
                stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(new GameProfile(profileId, "SkyBlock", properties)));
            });
        }
    }

    private static String modernMaterial(String material, int damage) {
        String color = COLORS[Math.clamp(damage, 0, COLORS.length - 1)];
        return switch (material.toLowerCase(Locale.ROOT)) {
            case "minecraft:skull" -> "minecraft:player_head";
            case "minecraft:wool" -> "minecraft:" + color + "_wool";
            case "minecraft:stained_glass" -> "minecraft:" + color + "_stained_glass";
            case "minecraft:stained_glass_pane" -> "minecraft:" + color + "_stained_glass_pane";
            case "minecraft:stained_hardened_clay" -> "minecraft:" + color + "_terracotta";
            case "minecraft:golden_rail" -> "minecraft:powered_rail";
            case "minecraft:reeds" -> "minecraft:sugar_cane";
            case "minecraft:fish" -> damage == 1 ? "minecraft:salmon" : "minecraft:cod";
            case "minecraft:log" -> "minecraft:" + new String[]{"oak", "spruce", "birch", "jungle"}[damage & 3] + "_log";
            case "minecraft:log2" -> damage == 1 ? "minecraft:dark_oak_log" : "minecraft:acacia_log";
            default -> material;
        };
    }

    static MutableComponent text(String value) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY.withItalic(false);
        int start = 0;
        for (int index = 0; index + 1 < value.length(); index++) {
            if (value.charAt(index) != 167) {
                continue;
            }
            result.append(Component.literal(value.substring(start, index)).setStyle(style));
            ChatFormatting format = ChatFormatting.getByCode(value.charAt(++index));
            if (format != null) {
                style = style.applyLegacyFormat(format);
                if (!style.isItalic()) {
                    style = style.withItalic(false);
                }
            }
            start = index + 1;
        }
        return result.append(Component.literal(value.substring(start)).setStyle(style));
    }
}
