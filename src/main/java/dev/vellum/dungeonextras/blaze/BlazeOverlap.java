package dev.vellum.dungeonextras.blaze;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class BlazeOverlap {
    private static final Pattern FLOOR = Pattern.compile(".*the catacombs \\([fm][1-7]\\).*");
    private static final float NEAR_DEPTH = 0.05f;
    private static final int[][] FACES = {
            {0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4},
            {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}
    };

    private record Projection(AABB box, List<Surface> faces, Area silhouette) {}

    record Surface(Area mask, int axis, double offset) {
        Vec3 pointOnFace(Matrix4fc inverse, Point2D.Double point) {
            Vec3 ray = unproject(inverse, point.x, point.y);
            return ray.scale(offset / coordinate(ray, axis));
        }
    }

    static boolean isCatacombsLine(String line) {
        return FLOOR.matcher(line.toLowerCase(Locale.ROOT)).matches();
    }

    static List<Surface> visibleSurfaces(Vec3 eye, Matrix4fc viewProjection, List<AABB> boxes, Predicate<Vec3> visible) {
        var viewport = new Area(new Rectangle2D.Double(-1, -1, 2, 2));
        var projections = new ArrayList<Projection>();
        for (AABB box : boxes) {
            List<Surface> faces = project(box.move(eye.scale(-1)), viewProjection);
            var silhouette = new Area();
            // A camera inside a hitbox has no exterior face on which to draw.
            for (Surface face : faces) silhouette.add(face.mask());
            silhouette.intersect(viewport);
            if (!silhouette.isEmpty()) projections.add(new Projection(box, faces, silhouette));
        }

        var inverse = new Matrix4f(viewProjection).invert();
        var overlaps = new HashMap<Projection, Area>();
        for (int first = 0; first < projections.size(); first++) {
            Projection a = projections.get(first);
            for (int second = first + 1; second < projections.size(); second++) {
                Projection b = projections.get(second);
                Area overlap = new Area(a.silhouette());
                overlap.intersect(b.silhouette());
                if (overlap.isEmpty()) continue;

                AABB front = visibleForeground(eye, inverse, overlap, a.box(), b.box(), visible);
                if (front != null) overlaps.computeIfAbsent(front == a.box() ? a : b, key -> new Area()).add(overlap);
            }
        }

        var painted = new Area();
        var surfaces = new ArrayList<Surface>();
        for (Projection projection : projections.stream().filter(overlaps::containsKey)
                .sorted(Comparator.comparingDouble(candidate -> candidate.box().distanceToSqr(eye))).toList()) {
            Area overlap = overlaps.get(projection);
            overlap.subtract(painted);
            for (Surface face : projection.faces()) {
                Area mask = new Area(overlap);
                mask.intersect(face.mask());
                if (!mask.isEmpty()) surfaces.add(new Surface(mask, face.axis(), face.offset()));
            }
            painted.add(overlap);
        }
        return surfaces;
    }

    private static List<Surface> project(AABB box, Matrix4fc matrix) {
        var corners = new Vector4f[8];
        for (int index = 0; index < corners.length; index++) {
            corners[index] = matrix.transform(new Vector4f(
                    (float) ((index & 1) == 0 ? box.minX : box.maxX),
                    (float) ((index & 2) == 0 ? box.minY : box.maxY),
                    (float) ((index & 4) == 0 ? box.minZ : box.maxZ), 1));
        }

        var faces = new ArrayList<Surface>();
        for (int faceIndex = 0; faceIndex < FACES.length; faceIndex++) {
            int axis = 2 - faceIndex / 2;
            boolean minFace = faceIndex % 2 == 0;
            double offset = coordinate(minFace ? box.getMinPosition() : box.getMaxPosition(), axis);
            if (minFace ? offset <= 0 : offset >= 0) continue;
            int[] face = FACES[faceIndex];
            var path = new Path2D.Double();
            Vector4f previous = corners[face[face.length - 1]];
            for (int index : face) {
                Vector4f current = corners[index];
                if ((previous.w >= NEAR_DEPTH) != (current.w >= NEAR_DEPTH)) {
                    float fraction = (NEAR_DEPTH - previous.w) / (current.w - previous.w);
                    append(path, previous.lerp(current, fraction, new Vector4f()));
                }
                if (current.w >= NEAR_DEPTH) append(path, current);
                previous = current;
            }
            if (path.getCurrentPoint() != null) {
                path.closePath();
                faces.add(new Surface(new Area(path), axis, offset));
            }
        }
        return faces;
    }

    private static void append(Path2D path, Vector4f point) {
        double x = point.x / point.w;
        double y = point.y / point.w;
        if (path.getCurrentPoint() == null) path.moveTo(x, y);
        else path.lineTo(x, y);
    }

    private static AABB visibleForeground(Vec3 eye, Matrix4fc inverse, Area overlap,
                                          AABB a, AABB b, Predicate<Vec3> visible) {
        var vertices = new ArrayList<Point2D.Double>();
        double x = 0;
        double y = 0;
        double[] point = new double[6];
        for (var path = overlap.getPathIterator(null); !path.isDone(); path.next()) {
            if (path.currentSegment(point) == PathIterator.SEG_CLOSE) continue;
            vertices.add(new Point2D.Double(point[0], point[1]));
            x += point[0];
            y += point[1];
        }
        double centerX = x / vertices.size();
        double centerY = y / vertices.size();
        double reach = Math.max(eye.distanceTo(a.getCenter()) + a.getSize() * 2,
                eye.distanceTo(b.getCenter()) + b.getSize() * 2);
        AABB centerHit = foregroundAlongRay(eye, inverse, centerX, centerY, reach, a, b, visible);
        if (centerHit != null) return centerHit;

        // Try just inside the corners and edges when a wall covers the center of the overlap.
        for (int index = 0; index < vertices.size(); index++) {
            var vertex = vertices.get(index);
            var next = vertices.get((index + 1) % vertices.size());
            AABB cornerHit = foregroundAlongRay(eye, inverse, vertex.x * 0.99 + centerX * 0.01,
                    vertex.y * 0.99 + centerY * 0.01, reach, a, b, visible);
            if (cornerHit != null) return cornerHit;
            AABB edgeHit = foregroundAlongRay(eye, inverse, (vertex.x + next.x) * 0.495 + centerX * 0.01,
                    (vertex.y + next.y) * 0.495 + centerY * 0.01, reach, a, b, visible);
            if (edgeHit != null) return edgeHit;
        }
        return null;
    }

    private static AABB foregroundAlongRay(Vec3 eye, Matrix4fc inverse, double x, double y, double reach,
                                           AABB a, AABB b, Predicate<Vec3> visible) {
        Vec3 direction = unproject(inverse, x, y).normalize();
        Vec3 end = eye.add(direction.scale(reach));
        Vec3 hitA = a.contains(eye) ? eye : a.clip(eye, end).orElse(null);
        Vec3 hitB = b.contains(eye) ? eye : b.clip(eye, end).orElse(null);
        if (hitA == null || hitB == null) return null;
        double depthA = eye.distanceToSqr(hitA);
        double depthB = eye.distanceToSqr(hitB);
        if (depthA < depthB && visible.test(hitB)) return a;
        if (depthB < depthA && visible.test(hitA)) return b;
        return null;
    }

    private static Vec3 unproject(Matrix4fc inverse, double x, double y) {
        Vector4f point = inverse.transform(new Vector4f((float) x, (float) y, 0.5f, 1));
        return new Vec3(point.x / point.w, point.y / point.w, point.z / point.w);
    }

    private static double coordinate(Vec3 point, int axis) {
        return switch (axis) {
            case 0 -> point.x;
            case 1 -> point.y;
            default -> point.z;
        };
    }

    private BlazeOverlap() {}
}
