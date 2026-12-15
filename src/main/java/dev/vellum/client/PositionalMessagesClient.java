package dev.vellum.client;

import com.mojang.brigadier.Command;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeons.PositionalMessages;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class PositionalMessagesClient {
    private static final PositionalMessages TRACKER = new PositionalMessages();
    private static final double PREVIEW_RANGE_SQUARED = 24 * 24;
    private static final int RING_SEGMENTS = 24;
    private static ClientLevel level;
    private static boolean previewEnabled;

    private PositionalMessagesClient() {}

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        updateLevel(client.level);
        var server = client.getCurrentServer();
        if (level != null && server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            TRACKER.observeChat(message);
        }
    }

    static int togglePreview(FabricClientCommandSource source) {
        previewEnabled = !previewEnabled;
        source.sendFeedback(Component.translatable(previewEnabled
                ? "command.vellum.test.positional.on" : "command.vellum.test.positional.off"));
        return Command.SINGLE_SUCCESS;
    }

    static void tick(Minecraft client) {
        updateLevel(client.level);
        if (!TRACKER.inBossRun() || client.player == null) {
            TRACKER.reset();
            return;
        }

        if (previewEnabled) drawPreview(client, client.player.position());
        if (!ChatCopyOption.POSITIONAL_MESSAGES.enabled() || client.player.isSpectator()) {
            TRACKER.reset();
            return;
        }

        var connection = client.getConnection();
        if (connection == null) return;

        var messages = VellumClient.positionMessages();
        var entered = TRACKER.enter(client.player.getX(), client.player.getY(), client.player.getZ(),
                trigger -> !messages.messageToSend(trigger).isBlank());
        for (var trigger : entered) {
            PartyChat.announce(connection, messages.messageToSend(trigger));
        }
    }

    private static void drawPreview(Minecraft client, Vec3 player) {
        try (var ignored = client.collectPerTickGizmos()) {
            for (var zone : PositionalMessages.zones()) {
                double distance = zone.distanceSquared(player.x, player.y, player.z);
                if (distance > PREVIEW_RANGE_SQUARED) continue;

                double radius = zone.radius();
                int color = distance <= radius * radius ? 0xff65e0a6 : 0xff62b9ff;
                var center = new Vec3(zone.x(), zone.y(), zone.z());
                Gizmos.circle(center, (float) radius, GizmoStyle.stroke(color, 1.5f)).setAlwaysOnTop();
                var previousXY = center.add(radius, 0, 0);
                var previousYZ = center.add(0, 0, radius);
                for (int point = 1; point <= RING_SEGMENTS; point++) {
                    double angle = 2 * Math.PI * point / RING_SEGMENTS;
                    double horizontal = Math.cos(angle) * radius;
                    double vertical = Math.sin(angle) * radius;
                    var nextXY = center.add(horizontal, vertical, 0);
                    var nextYZ = center.add(0, vertical, horizontal);
                    Gizmos.line(previousXY, nextXY, color, 1.5f).setAlwaysOnTop();
                    Gizmos.line(previousYZ, nextYZ, color, 1.5f).setAlwaysOnTop();
                    previousXY = nextXY;
                    previousYZ = nextYZ;
                }
            }
        }
    }

    private static void updateLevel(ClientLevel currentLevel) {
        if (level != currentLevel) {
            TRACKER.resetRun();
            level = currentLevel;
        }
    }
}
