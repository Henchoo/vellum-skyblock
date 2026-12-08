package dev.vellum.client;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.mobtracker.MobTrackerCatalog;
import dev.vellum.mobtracker.MobTrackerScreen;
import dev.vellum.mobtracker.MobTrackerSettings;
import java.util.HashMap;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;

final class MobTrackerClient {
    private static final int LINE_COLOR = 0xFFE1A17D;
    private static final String AMBIGUOUS = "";

    private MobTrackerClient() {}

    private static final class Config {
        private static final MobTrackerSettings SETTINGS = new MobTrackerSettings(
                FabricLoader.getInstance().getConfigDir().resolve("vellum-mob-tracker.properties"));
    }

    static void open(Minecraft client) {
        client.schedule(() -> client.gui.setScreen(new MobTrackerScreen(Config.SETTINGS)));
    }

    static void tick(Minecraft client) {
        var settings = Config.SETTINGS;
        var player = client.player;
        var level = client.level;
        var server = client.getCurrentServer();
        if (!settings.hasSelection() || player == null || level == null || server == null) return;
        var sidebar = SkyBlockChatTabs.sidebar(client);
        if (sidebar == null || !ChatChannel.isSkyBlock(ServerAddress.parseString(server.ip).getHost(),
                sidebar.getDisplayName().getString())) return;

        var targets = findTargets(level, player, settings);
        if (targets.isEmpty()) return;
        var start = player.getEyePosition().add(0, -0.3, 0);
        try (var ignored = client.collectPerTickGizmos()) {
            for (var mob : targets) {
                Gizmos.line(start, mob.getBoundingBox().getCenter(), LINE_COLOR, 2.0f).setAlwaysOnTop();
            }
        }
    }

    static List<Mob> findTargets(ClientLevel level, Entity player, MobTrackerSettings settings) {
        var direct = new HashMap<Mob, String>();
        var tags = new HashMap<Mob, String>();
        int labelRange = settings.range() + 12;
        for (Entity entity : level.entitiesForRendering()) {
            var name = entity.getCustomName();
            if (name == null || !entity.isAlive()) continue;
            if (entity instanceof Mob mob && settings.inRange(player.distanceToSqr(mob))) {
                var entry = MobTrackerCatalog.identify(name.getString());
                if (matchesType(mob, entry)) direct.put(mob, entry.key());
            } else if (entity instanceof ArmorStand stand && player.distanceToSqr(stand) <= labelRange * labelRange) {
                var entry = MobTrackerCatalog.identify(name.getString());
                if (entry == null) continue;
                var mob = taggedMob(level, stand, entry);
                if (mob != null && settings.inRange(player.distanceToSqr(mob))) {
                    tags.merge(mob, entry.key(), (first, second) -> first.equals(second) ? first : AMBIGUOUS);
                }
            }
        }

        tags.putAll(direct);
        return tags.entrySet().stream().filter(target -> settings.isTracked(target.getValue()))
                .map(java.util.Map.Entry::getKey).toList();
    }

    private static Mob taggedMob(ClientLevel level, ArmorStand stand, MobTrackerCatalog.Entry entry) {
        var nearby = AABB.ofSize(stand.position().add(0, -5, 0), 1.4, 12, 1.4);
        var candidates = level.getEntitiesOfClass(Mob.class, nearby, mob -> {
            double dx = stand.getX() - mob.getX();
            double dz = stand.getZ() - mob.getZ();
            return mob.isAlive() && matchesType(mob, entry)
                    && MobTrackerCatalog.nearNameTag(dx * dx + dz * dz, stand.getY() - mob.getY(), mob.getBbHeight());
        });
        return candidates.size() == 1 ? candidates.getFirst() : null;
    }

    private static boolean matchesType(Mob mob, MobTrackerCatalog.Entry entry) {
        return entry != null && entry.entityTypes().contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
    }
}
