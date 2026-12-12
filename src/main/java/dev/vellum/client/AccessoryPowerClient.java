package dev.vellum.client;

import dev.vellum.accessorypower.AccessoryPower;
import dev.vellum.accessorypower.ProfilePower;
import dev.vellum.chat.PartyCommands;
import dev.vellum.chattabs.ChatChannel;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.component.DataComponents;

final class AccessoryPowerClient {
    private static ClientPacketListener connection;
    private static ClientLevel level;
    private static OptionalInt power = OptionalInt.empty();
    private static Lookup pendingLookup;

    private record Lookup(ClientPacketListener connection) {}

    private static final class Api {
        static final ProfilePower PROFILE_POWER = ProfilePower.configured();
    }

    private AccessoryPowerClient() {}

    static void cancelLookup() {
        pendingLookup = null;
    }

    static void reply(Minecraft client, ClientPacketListener requestedConnection) {
        if (pendingLookup != null && pendingLookup.connection() == requestedConnection) return;
        var account = client.getUser().getProfileId();
        var request = new Lookup(requestedConnection);
        pendingLookup = request;
        Api.PROFILE_POWER.lookup(account).thenAccept(result -> client.execute(() -> {
            if (pendingLookup != request) return;
            cancelLookup();
            if (client.getConnection() != requestedConnection || !account.equals(client.getUser().getProfileId())) return;

            String reply = result.isPresent() ? PartyCommands.profilePowerReply(result.getAsInt())
                    : PartyCommands.magicalPowerReply(read(client));
            PartyChat.reply(requestedConnection, reply);
        }));
    }

    private static void updateSession(Minecraft client) {
        if (connection != client.getConnection() || level != client.level) {
            connection = client.getConnection();
            level = client.level;
            power = OptionalInt.empty();
        }
    }

    static OptionalInt read(Minecraft client) {
        updateSession(client);
        if (!inSkyBlock(client)) return OptionalInt.empty();
        for (var entry : connection.getListedOnlinePlayers()) {
            var displayName = entry.getTabListDisplayName();
            if (displayName == null) continue;
            var observed = AccessoryPower.fromSummary(displayName.getString());
            if (observed.isPresent()) return observed;
        }
        return power;
    }

    static void tick(Minecraft client) {
        updateSession(client);
        if (!(client.gui.screen() instanceof ContainerScreen screen)) return;
        String title = screen.getTitle().getString();
        boolean bag = AccessoryPower.isBag(title);
        boolean bags = title.equals("Your Bags");
        if (!bag && !bags && !AccessoryPower.isMaxwellMenu(title)) return;
        if (!inSkyBlock(client)) return;

        var menu = screen.getMenu();
        int end = menu.getRowCount() * 9;
        // The Accessory Bag puts its summary in the controls below the accessories.
        int start = bag ? end - 9 : 0;
        for (int slot = start; slot < end; slot++) {
            var stack = menu.getSlot(slot).getItem();
            if (bags && !stack.getHoverName().getString().equals("Accessory Bag")) continue;
            var lore = stack.get(DataComponents.LORE);
            if (lore == null) continue;
            for (var line : lore.lines()) {
                var observed = AccessoryPower.fromSummary(line.getString());
                if (observed.isPresent()) {
                    power = observed;
                    return;
                }
            }
        }
    }

    private static boolean inSkyBlock(Minecraft client) {
        var server = connection == null ? null : connection.getServerData();
        var sidebar = SkyBlockChatTabs.sidebar(client);
        return server != null && sidebar != null && ChatChannel.isSkyBlock(
                ServerAddress.parseString(server.ip).getHost(), sidebar.getDisplayName().getString());
    }
}
