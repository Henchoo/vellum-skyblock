package dev.vellum.client;

import com.google.gson.JsonParser;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeons.M7Dragon;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;

public final class DungeonsClient {
    private static final int UNIDENTIFIED_DRAGON_OUTLINE = 0xffffffff;
    private static ClientLevel phaseLevel;
    private static final WeakHashMap<EnderDragon, M7Dragon> dragons = new WeakHashMap<>();

    private DungeonsClient() {}

    public static void observeChat(String message) {
        var client = Minecraft.getInstance();
        boolean active = phaseLevel != null && phaseLevel == client.level;
        if (M7Dragon.phaseAfter(message, active) == active) return;
        var server = client.getCurrentServer();
        if (server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            phaseLevel = active ? null : client.level;
            dragons.clear();
        }
    }

    public static void tick(Minecraft client) {
        if (phaseLevel == null) return;
        if (phaseLevel != client.level) {
            phaseLevel = null;
            dragons.clear();
            return;
        }
        boolean aim = ChatCopyOption.DRAGON_AIM_WAYPOINTS.enabled();
        boolean stacks = ChatCopyOption.ARROW_STACK_WAYPOINTS.enabled();
        if (!aim && !stacks) return;
        try (var ignored = client.collectPerTickGizmos()) {
            for (var dragon : M7Dragon.values()) {
                var fill = GizmoStyle.fill(0x80000000 | dragon.color);
                if (aim) mark(dragon.aim, fill);
                if (stacks) dragon.stacks.forEach(point -> mark(point, fill));
            }
        }
    }

    private static void mark(M7Dragon.Point point, GizmoStyle fill) {
        Gizmos.cuboid(new BlockPos(point.x(), point.y(), point.z()), fill).setAlwaysOnTop();
    }

    public static int outline(EnderDragon entity) {
        if (entity.level() != phaseLevel || !ChatCopyOption.GLOWING_DRAGONS.enabled()) return 0;
        var dragon = dragons.get(entity);
        if (dragon == null) {
            dragon = identify(entity);
            if (dragon == null) return UNIDENTIFIED_DRAGON_OUTLINE;
            dragons.put(entity, dragon);
        }
        return 0xff000000 | dragon.color;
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
