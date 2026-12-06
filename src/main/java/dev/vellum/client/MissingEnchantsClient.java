package dev.vellum.client;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.missingenchants.MissingEnchants;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
        if (!ChatCopyOption.MISSING_ENCHANTS.enabled()) return;
        var client = Minecraft.getInstance();
        if (ChatCopyOption.ENCHANTS_REQUIRE_SHIFT.enabled() && !VellumKeybind.ENCHANT_REVEAL.held()) return;

        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) return;
        var connection = client.getConnection();
        var server = connection == null ? null : connection.getServerData();
        var sidebar = server == null ? null : SkyBlockChatTabs.sidebar(client);
        if (sidebar == null || !ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString())) return;

        String type = Catalog.DATA.itemType(lines.stream().map(Component::getString).toList());
        if (type.isEmpty()) return;
        var tag = custom.copyTag();
        // Accept both modern flattened SkyBlock custom data and legacy ExtraAttributes.
        var attributes = tag.getCompound("ExtraAttributes").orElse(tag);
        if (attributes.getStringOr("id", "").isEmpty()) return;
        var enchants = attributes.getCompoundOrEmpty("enchantments");
        var applied = new HashMap<String, Integer>();
        for (String id : enchants.keySet()) {
            enchants.getInt(id).ifPresent(level -> applied.put(id, level));
        }

        var result = Catalog.DATA.inspect(type, applied);
        appendGroup(lines, "tooltip.vellum.enchants.missing", result.missing(), ChatFormatting.RED);
        appendGroup(lines, "tooltip.vellum.enchants.upgrades", result.upgrades(), ChatFormatting.YELLOW);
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
                    "/assets/vellum/missingenchants/enchants.json");
                 var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return new MissingEnchants(reader);
            } catch (IOException failed) {
                throw new java.io.UncheckedIOException(failed);
            }
        }
    }
}
