package dev.vellum.dungeonextras.blaze;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

final class BlazeOverlapTest {
    private final Matrix4f viewProjection = new Matrix4f().perspective((float) Math.toRadians(90), 1, 0.05f, 100);
    private final AABB front = new AABB(1.7, -0.3, -5.6, 2.3, 0.3, -5);
    private final AABB rear = new AABB(3.7, -0.3, -10.6, 4.3, 0.3, -10);

    @Test
    void highlightsOffCenterOverlapsOnBothSidesRegardlessOfEntityOrder() {
        AABB leftFront = front.move(-4, 0, 0);
        AABB leftRear = rear.move(-8, 0, 0);
        Area mask = highlight(rear, leftFront, front, leftRear);
        assertTrue(mask.contains(-0.4, 0));
        assertTrue(mask.contains(0.4, 0));
        assertTrue(mask.equals(highlight(front, leftRear, rear, leftFront)));
    }

    @Test
    void clearsWhenBlazesSeparateAndIgnoresOverlapOutsideTheView() {
        assertTrue(highlight(front, rear).contains(0.4, 0));
        assertTrue(highlight(front, rear.move(2, 0, 0)).isEmpty());
        assertTrue(highlight(front.move(8, 0, 0), rear.move(16, 0, 0)).isEmpty());
        assertTrue(highlight(front.move(0, 0, 15), rear.move(0, 0, 30)).isEmpty());
        assertTrue(highlight(front, front).isEmpty());
    }

    @Test
    void ignoresOverlapWhenTheRearBlazeIsBehindABlock() {
        assertTrue(BlazeOverlap.visibleSurfaces(Vec3.ZERO, viewProjection, List.of(front, rear),
                point -> point.z > -8).isEmpty());
    }

    @Test
    void highlightsWhenTheCenterIsBlockedButAnEdgeStillOverlaps() {
        assertFalse(BlazeOverlap.visibleSurfaces(Vec3.ZERO, viewProjection, List.of(front, rear),
                point -> point.y > 0.15).isEmpty());
    }

    @Test
    void masksOnlyTheSharedPartOfTheProjectedHitboxes() {
        var mask = highlight(front, rear);
        assertTrue(mask.contains(0.4, 0));
        assertFalse(mask.contains(0.32, 0));
        assertFalse(mask.contains(0.4, 0.05));
        assertTrue(mask.equals(highlight(rear, front)));
    }
    @Test
    void projectsTheFillOntoTheNearHitboxForWorldDepthTesting() {
        var surfaces = BlazeOverlap.visibleSurfaces(Vec3.ZERO, viewProjection, List.of(rear, front), point -> true);
        var surface = surfaces.stream().filter(candidate -> candidate.mask().contains(0.4, 0)).findFirst().orElseThrow();
        var center = surface.pointOnFace(new Matrix4f(viewProjection).invert(), new java.awt.geom.Point2D.Double(0.4, 0));
        assertEquals(front.maxZ, center.z, 1e-6);
        assertTrue(center.x >= front.minX && center.x <= front.maxX);
    }
    @Test
    void tessellatesTheCombinedMaskWithoutFillingHolesOrDrawingSharedPixelsTwice() {
        var mask = new Area(new Rectangle2D.Double(0, 0, 0.75, 1));
        mask.add(new Area(new Rectangle2D.Double(0.25, 0, 0.75, 1)));
        mask.subtract(new Area(new Rectangle2D.Double(0.25, 0.25, 0.5, 0.5)));
        var quads = BlazeOverlapMask.quads(mask);
        assertEquals(4, quads.size());
        double filledArea = quads.stream().mapToDouble(quad -> {
            double bottomWidth = quad.bottomRight().x - quad.bottomLeft().x;
            double topWidth = quad.topRight().x - quad.topLeft().x;
            return (bottomWidth + topWidth) * (quad.topLeft().y - quad.bottomLeft().y) / 2;
        }).sum();
        assertEquals(0.75, filledArea, 1e-8);
    }
    @Test
    void enlargesTheProjectedOverlapToIncludeTheRods() {
        var offset = new Vec3(0.125, 0.25, -0.125);
        var enlarged = BlazeOverlapVisual.rodBounds(front, offset, 1);
        assertEquals(1.5, enlarged.getXsize(), 1e-8);
        assertEquals(1.5, enlarged.getZsize(), 1e-8);
        assertEquals(front.getYsize(), enlarged.getYsize(), 1e-8);
        assertEquals(0, front.getCenter().add(offset).distanceTo(enlarged.getCenter()), 1e-8);
        assertEquals(3, BlazeOverlapVisual.rodBounds(front, Vec3.ZERO, 2).getXsize(), 1e-8);

        var separatedBodies = rear.move(1.5, 0, 0);
        assertTrue(highlight(front, separatedBodies).isEmpty());
        assertFalse(highlight(BlazeOverlapVisual.rodBounds(front, Vec3.ZERO, 1),
                BlazeOverlapVisual.rodBounds(separatedBodies, Vec3.ZERO, 1)).isEmpty());
    }

    @Test
    void recognizesCatacombsContext() {
        assertTrue(BlazeOverlap.isCatacombsLine(" ⏣ The Catacombs (F7)"));
        assertTrue(BlazeOverlap.isCatacombsLine("The Catacombs (M3)"));
        assertFalse(BlazeOverlap.isCatacombsLine("Dungeon Hub"));
        assertFalse(BlazeOverlap.isCatacombsLine("Crimson Isle"));
    }

    private Area highlight(AABB... blazes) {
        var mask = new Area();
        for (var surface : BlazeOverlap.visibleSurfaces(Vec3.ZERO, viewProjection, List.of(blazes), point -> true)) {
            mask.add(surface.mask());
        }
        return mask;
    }
}
