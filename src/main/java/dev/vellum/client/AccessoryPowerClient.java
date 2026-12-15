package dev.vellum.client;

import dev.vellum.accessorypower.AccessoryPower;
import dev.vellum.accessorypower.ProfilePower;
import dev.vellum.chat.PartyCommands;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.chatcopy.ChatCopyOption;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.component.DataComponents;

final class AccessoryPowerClient {
    private static ClientPacketListener connection;
    private static ClientLevel level;
    private static Optional<AccessoryPower.Reading> power = Optional.empty();
    private static Optional<String> activeProfile = Optional.empty();
    private static Lookup pendingLookup;

    private record Lookup(ClientPacketListener connection, ClientLevel level, Optional<String> profile) {}

    private static final class Api {
        static final ProfilePower PROFILE_POWER = ProfilePower.configured();
    }

    private AccessoryPowerClient() {}

    static void cancelLookup() {
        pendingLookup = null;
    }

    static void reply(Minecraft client, ClientPacketListener requestedConnection) {
        var profile = currentProfile(client);
        var request = new Lookup(requestedConnection, client.level, profile);
        if (request.equals(pendingLookup)) return;
        var account = client.getUser().getProfileId();
        pendingLookup = request;
        Api.PROFILE_POWER.lookup(account, profile).thenAccept(result -> client.execute(() -> {
            if (pendingLookup != request) return;
            cancelLookup();
            if (!ChatCopyOption.PARTY_MAGICAL_POWER.enabled()
                    || client.getConnection() != requestedConnection || client.level != request.level()
                    || !account.equals(client.getUser().getProfileId())) return;
            if (!profile.equals(currentProfile(client))) {
                reply(client, requestedConnection);
                return;
            }

            String reply = result.isPresent() ? PartyCommands.profilePowerReply(result.getAsInt())
                    : PartyCommands.magicalPowerReply(inSkyBlock(client) ? power : Optional.empty());
            PartyChat.reply(requestedConnection, reply);
        }));
    }

    private static Optional<String> currentProfile(Minecraft client) {
        updateSession(client);
        if (!inSkyBlock(client)) return Optional.empty();
        for (var entry : connection.getListedOnlinePlayers()) {
            var name = entry.getTabListDisplayName();
            if (name == null) continue;
            var profile = ProfilePower.fromTabLine(name.getString());
            if (profile.isEmpty()) continue;
            if (activeProfile.isPresent() && !activeProfile.equals(profile)) power = Optional.empty();
            activeProfile = profile;
            break;
        }
        return activeProfile;
    }

    private static void updateSession(Minecraft client) {
        if (connection != client.getConnection() || level != client.level) {
            connection = client.getConnection();
            level = client.level;
            activeProfile = Optional.empty();
            power = Optional.empty();
        }
    }

    static void tick(Minecraft client) {
        updateSession(client);
        if (!(client.gui.screen() instanceof ContainerScreen screen)) return;
        String title = screen.getTitle().getString();
        boolean bag = AccessoryPower.isBag(title);
        boolean bags = title.equals("Your Bags");
        boolean maxwell = AccessoryPower.isMaxwellMenu(title);
        if (!bag && !bags && !maxwell) return;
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
                    String source = maxwell ? "Maxwell" : "Accessory Bag";
                    currentProfile(client);
                    power = Optional.of(new AccessoryPower.Reading(observed.getAsInt(), source));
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
