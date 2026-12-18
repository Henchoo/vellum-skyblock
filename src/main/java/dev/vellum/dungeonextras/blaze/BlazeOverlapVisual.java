package dev.vellum.dungeonextras.blaze;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.dungeonextras.DungeonExtrasSettings;
import java.util.ArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class BlazeOverlapVisual {
    private static final BlazeDungeonContext<ClientLevel> DUNGEON = new BlazeDungeonContext<>();
    private static boolean testing;

    public static boolean toggleTesting() {
        testing = !testing;
        return testing;
    }

    public static void stopTesting() {
        testing = false;
    }

    public static void disconnect() {
        stopTesting();
        DUNGEON.clear();
    }

    public static void observeSystemChat(String message) {
        var client = Minecraft.getInstance();
        if (client.level != null && isHypixel(client)) DUNGEON.observeChat(client.level, message);
    }

    public static boolean enabled() {
        return testing || DungeonExtrasSettings.BLAZE_OVERLAP.value().getAsInt() != 0;
    }

    public static void extract(Camera camera, float partialTick) {
        int color = DungeonExtrasSettings.BLAZE_OVERLAP_COLOR.value().getAsInt();
        int opacity = color >>> 24;
        if (opacity == 0) return;
        Minecraft client = Minecraft.getInstance();
        var player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || camera.entity() != player
                || player.isSpectator() || client.gui.screen() != null || !DUNGEON.active(level, testing, DungeonExtrasSettings.BLAZE_OVERLAP.value().getAsInt() != 0,
                        () -> isCatacombs(client, level))) {
            return;
        }

        Vec3 eye = camera.position();
        var boxes = new ArrayList<AABB>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof Blaze blaze) || !blaze.isAlive() || blaze.isInvisibleTo(player)) continue;
            AABB box = rodBounds(blaze.getBoundingBox(), blaze.getPosition(partialTick).subtract(blaze.position()), blaze.getScale());
            if (!camera.getCullFrustum().isVisible(box)) continue;
            boxes.add(box);
        }

        var viewProjection = camera.getViewRotationProjectionMatrix(new Matrix4f());
        var surfaces = BlazeOverlap.visibleSurfaces(eye, viewProjection, boxes,
                point -> level.clip(new ClipContext(eye, point, ClipContext.Block.OUTLINE,
                        ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS);
        if (surfaces.isEmpty()) return;

        var inverseProjection = viewProjection.invert();
        var fill = GizmoStyle.fill(color);
        for (var surface : surfaces) {
            for (var quad : BlazeOverlapMask.quads(surface.mask())) {
                Gizmos.rect(eye.add(surface.pointOnFace(inverseProjection, quad.bottomLeft())),
                        eye.add(surface.pointOnFace(inverseProjection, quad.bottomRight())),
                        eye.add(surface.pointOnFace(inverseProjection, quad.topRight())),
                        eye.add(surface.pointOnFace(inverseProjection, quad.topLeft())), fill);
            }
        }
    }

    static AABB rodBounds(AABB hitbox, Vec3 renderOffset, float scale) {
        // The outer ring orbits at 9 model pixels. Allow for the corner of each
        // 2-pixel-wide rod as the Blaze turns, rounding up to 12 pixels.
        double halfWidth = 12.0 / 16.0 * scale;
        double expandX = Math.max(0, halfWidth - hitbox.getXsize() / 2);
        double expandZ = Math.max(0, halfWidth - hitbox.getZsize() / 2);
        return hitbox.inflate(expandX, 0, expandZ).move(renderOffset);
    }

    private static boolean isHypixel(Minecraft client) {
        var server = client.getCurrentServer();
        return server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost());
    }

    private static boolean isCatacombs(Minecraft client, ClientLevel level) {
        if (!isHypixel(client)) return false;
        var scoreboard = level.getScoreboard();
        var team = scoreboard.getPlayersTeam(client.player.getScoreboardName());
        var sidebar = team == null ? null : team.getColor()
                .map(color -> scoreboard.getDisplayObjective(color.displaySlot())).orElse(null);
        if (sidebar == null) sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null) return false;
        if (isCatacombsLine(sidebar.getDisplayName())) return true;
        return scoreboard.listPlayerScores(sidebar).stream()
                .anyMatch(score -> isCatacombsLine(PlayerTeam.formatNameForTeam(
                        scoreboard.getPlayersTeam(score.owner()), score.ownerName())));
    }

    private static boolean isCatacombsLine(Component line) {
        return BlazeOverlap.isCatacombsLine(line.getString());
    }

    private BlazeOverlapVisual() {}
}
