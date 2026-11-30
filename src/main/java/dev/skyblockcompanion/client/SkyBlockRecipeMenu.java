package dev.skyblockcompanion.client;

import dev.skyblockcompanion.chattabs.ChatChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class SkyBlockRecipeMenu {
    private SkyBlockRecipeMenu() {}

    public static boolean available() {
        var client = Minecraft.getInstance();
        var server = client.getCurrentServer();
        return client.getConnection() != null && server != null
                && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost());
    }

    public static void open(String itemId) {
        Minecraft.getInstance().getConnection().sendCommand("viewrecipe " + itemId);
    }
}
