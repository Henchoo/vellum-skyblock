package dev.celestia.client;

import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.chattabs.ChatChannel;
import dev.celestia.missingenchants.MissingEnchants;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class MissingEnchantsClient {
    private MissingEnchantsClient() {}

    static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> append(stack, lines));
    }

    private static void append(ItemStack stack, List<Component> lines) {
        boolean missing = ChatCopyOption.MISSING_ENCHANTS.enabled();
        boolean upgrades = ChatCopyOption.ENCHANTMENT_UPGRADES.enabled();
        if (!missing && !upgrades) return;
        var client = Minecraft.getInstance();
        if (ChatCopyOption.ENCHANTS_REQUIRE_SHIFT.enabled() && !CelestiaKeybind.ENCHANT_REVEAL.held()) return;

        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) return;
        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        var sidebar = server == null ? null : SkyBlockChatTabs.sidebar(client);
        if (sidebar == null || !ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString())) return;

        var type = Catalog.DATA.itemType(lines.stream().map(Component::getString).toList());
        if (type == null) return;
        var tag = custom.copyTag();
        // Accept both modern flattened SkyBlock custom data and legacy ExtraAttributes.
        var attributes = tag.getCompound("ExtraAttributes").orElse(tag);
        if (attributes.getStringOr("id", "").isEmpty()) return;
        var enchants = attributes.getCompoundOrEmpty("enchantments");
        var applied = new HashMap<String, Integer>();
        for (String id : enchants.keySet()) {
            enchants.getInt(id).ifPresent(level -> applied.put(id, level));
        }

        insertHints(lines, type.rarityLine(), Catalog.DATA.inspect(type.name(), applied), missing, upgrades);
    }

    static void insertHints(List<Component> lines, int rarityLine, MissingEnchants.Result result,
                            boolean missing, boolean upgrades) {
        List<Component> hints = new ArrayList<>();
        if (missing) appendGroup(hints, "tooltip.celestia.enchants.missing", result.missing(), ChatFormatting.RED);
        if (upgrades) appendGroup(hints, "tooltip.celestia.enchants.upgrades", result.upgrades(), ChatFormatting.YELLOW);
        if (hints.isEmpty()) return;

        if (rarityLine > 1 && lines.get(rarityLine - 1).getString().isBlank()) {
            lines.addAll(rarityLine - 1, hints);
        } else {
            hints.add(Component.empty());
            lines.addAll(rarityLine, hints);
        }
    }

    private static void appendGroup(List<Component> lines, String title, List<String> entries, ChatFormatting color) {
        if (entries.isEmpty()) return;
        lines.add(Component.empty());
        lines.add(Component.translatable(title).withStyle(color));
        for (int start = 0; start < entries.size(); start += 3) {
            lines.add(Component.literal(String.join(", ", entries.subList(start, Math.min(start + 3, entries.size()))))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static final class Catalog {
        private static final MissingEnchants DATA = load();

        private static MissingEnchants load() {
            try (var input = MissingEnchantsClient.class.getResourceAsStream(
                    "/assets/celestia/missingenchants/enchants.json");
                 var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return new MissingEnchants(reader);
            } catch (IOException failed) {
                throw new java.io.UncheckedIOException(failed);
            }
        }
    }
}
