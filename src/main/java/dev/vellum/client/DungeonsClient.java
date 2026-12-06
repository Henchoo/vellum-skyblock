package dev.vellum.client;

import com.mojang.brigadier.Command;
import com.google.gson.JsonParser;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeons.M7Dragon;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DungeonsClient {
    private static final int UNIDENTIFIED_DRAGON_OUTLINE = 0xffffffff;
    private static final double STACK_LINE_HIDE_DISTANCE_SQUARED = 5.0 * 5.0;
    private static final float STACK_LINE_WIDTH = 2.5f;
    private static final int SPAWN_CUE_TIMEOUT_TICKS = 160;
    private static final M7Dragon PREVIEW_DRAGON = M7Dragon.ICE;
    private static ClientLevel phaseLevel;
    private static final WeakHashMap<EnderDragon, M7Dragon> dragons = new WeakHashMap<>();
    private static final EnumMap<M7Dragon, Long> pendingSpawns = new EnumMap<>(M7Dragon.class);
    private static DragonPreview preview;

    private record DragonPreview(ClientLevel level, BlockPos stack, Vec3 target) {}

    private DungeonsClient() {}

    static int toggleDragonPreview(FabricClientCommandSource source) {
        var client = source.getClient();
        var player = client.player;
        if (client.level == null || player == null) {
            source.sendError(Component.literal("Join a world to preview the M7 dragon."));
            return 0;
        }
        if (preview != null && preview.level() == client.level) {
            preview = null;
            source.sendFeedback(Component.literal("M7 dragon preview cleared."));
        } else {
            Vec3 origin = player.position();
            Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
            BlockPos stack = BlockPos.containing(origin.add(forward.scale(8)));
            Vec3 target = origin.add(forward.scale(16)).add(0, 2, 0);
            preview = new DragonPreview(client.level, stack, target);
            source.sendFeedback(Component.literal("M7 dragon preview placed ahead of you. Run the command again to clear it."));
        }
        return Command.SINGLE_SUCCESS;
    }

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        boolean active = phaseLevel != null && phaseLevel == client.level;
        if (M7Dragon.phaseAfter(message, active) == active) return;
        var server = client.getCurrentServer();
        if (server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            phaseLevel = active ? null : client.level;
            dragons.clear();
            pendingSpawns.clear();
        }
    }

    public static void observeParticles(ClientLevel level, ClientboundLevelParticlesPacket packet) {
        if (phaseLevel == null || phaseLevel != level || packet.particle().getType() != ParticleTypes.FLAME) return;
        var dragon = M7Dragon.fromFlameCue(packet.x(), packet.y(), packet.z(), packet.count(),
                packet.xDist(), packet.yDist(), packet.zDist(), packet.xMaxSpeed(), packet.yMaxSpeed(), packet.zMaxSpeed());
        if (dragon != null) pendingSpawns.putIfAbsent(dragon, level.getGameTime() + SPAWN_CUE_TIMEOUT_TICKS);
    }

    public static void tick(Minecraft client) {
        if (phaseLevel != null && phaseLevel != client.level) {
            phaseLevel = null;
            dragons.clear();
            pendingSpawns.clear();
        }
        if (!pendingSpawns.isEmpty()) {
            long now = phaseLevel.getGameTime();
            pendingSpawns.values().removeIf(deadline -> now >= deadline);
        }
        if (preview != null && preview.level() != client.level) preview = null;

        boolean aim = phaseLevel != null && ChatCopyOption.DRAGON_AIM_WAYPOINTS.enabled();
        boolean stacks = phaseLevel != null && ChatCopyOption.ARROW_STACK_WAYPOINTS.enabled();
        if (!aim && !stacks && preview == null) return;
        try (var ignored = client.collectPerTickGizmos()) {
            if (aim || stacks) {
                for (var dragon : M7Dragon.values()) {
                    if (aim) mark(blockPos(dragon.aim), dragon);
                    if (stacks) dragon.stacks.forEach(point -> mark(blockPos(point), dragon));
                }
            }
            if (stacks && client.player != null) drawStackLines(client.player.position());
            if (preview != null && client.player != null) drawPreview(client.player.position());
        }
    }

    private static void drawPreview(Vec3 playerPosition) {
        mark(preview.stack(), PREVIEW_DRAGON);
        Vec3 target = preview.target();
        var marker = AABB.ofSize(target, 2, 1, 2);
        Gizmos.cuboid(marker, GizmoStyle.stroke(0xff000000 | PREVIEW_DRAGON.color, STACK_LINE_WIDTH)).setAlwaysOnTop();
        drawStackLine(preview.stack(), target, playerPosition, PREVIEW_DRAGON);
    }

    private static void drawStackLines(Vec3 playerPosition) {
        var active = EnumSet.noneOf(M7Dragon.class);
        active.addAll(pendingSpawns.keySet());
        for (Entity entity : phaseLevel.entitiesForRendering()) {
            if (!(entity instanceof EnderDragon dragon) || !dragon.isAlive()) continue;
            M7Dragon type = dragons.computeIfAbsent(dragon, DungeonsClient::identify);
            if (type == null) continue;
            pendingSpawns.remove(type);
            active.add(type);
        }

        for (M7Dragon type : active) {
            Vec3 target = Vec3.atCenterOf(blockPos(type.aim));
            for (M7Dragon.Point point : type.stacks) {
                drawStackLine(blockPos(point), target, playerPosition, type);
            }
        }
    }

    private static void drawStackLine(BlockPos stack, Vec3 target, Vec3 playerPosition, M7Dragon type) {
        Vec3 stackCenter = Vec3.atCenterOf(stack);
        if (playerPosition.distanceToSqr(stackCenter) <= STACK_LINE_HIDE_DISTANCE_SQUARED) return;
        Gizmos.line(stackCenter, target, 0xff000000 | type.color, STACK_LINE_WIDTH).setAlwaysOnTop();
    }

    private static BlockPos blockPos(M7Dragon.Point point) {
        return new BlockPos(point.x(), point.y(), point.z());
    }

    private static void mark(BlockPos point, M7Dragon type) {
        Gizmos.cuboid(point, GizmoStyle.fill(0x80000000 | type.color)).setAlwaysOnTop();
    }

    public static int outline(EnderDragon entity) {
        if (entity.level() != phaseLevel || !ChatCopyOption.GLOWING_DRAGONS.enabled()) return 0;
        var dragon = dragons.computeIfAbsent(entity, DungeonsClient::identify);
        return dragon == null ? UNIDENTIFIED_DRAGON_OUTLINE : 0xff000000 | dragon.color;
    }

    private static M7Dragon identify(EnderDragon dragon) {
        for (var stand : dragon.level().getEntitiesOfClass(ArmorStand.class, dragon.getBoundingBox().inflate(0, 2, 0))) {
            var profile = stand.getItemBySlot(EquipmentSlot.HEAD).get(DataComponents.PROFILE);
            if (profile == null) continue;
            for (var property : profile.partialProfile().properties().get("textures")) {
                try {
                    var bytes = Base64.getDecoder().decode(property.value());
                    var json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                    var textures = json.getAsJsonObject("textures");
                    if (textures == null) continue;
                    var skin = textures.getAsJsonObject("SKIN");
                    if (skin == null || !skin.has("url")) continue;
                    var type = M7Dragon.fromTexture(skin.get("url").getAsString());
                    if (type != null) return type;
                } catch (RuntimeException ignored) {
                    // A nearby cosmetic head may contain an unrelated or malformed profile.
                }
            }
        }
        return null;
    }
}
