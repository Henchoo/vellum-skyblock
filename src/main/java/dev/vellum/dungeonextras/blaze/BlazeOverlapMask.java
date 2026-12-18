package dev.vellum.dungeonextras.blaze;

import java.awt.geom.Area;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

final class BlazeOverlapMask {
    record Quad(Point2D.Double bottomLeft, Point2D.Double bottomRight,
                Point2D.Double topRight, Point2D.Double topLeft) {}

    private record Edge(Point2D.Double start, Point2D.Double end) {
        double xAt(double y) {
            return start.x + (end.x - start.x) * (y - start.y) / (end.y - start.y);
        }

        boolean crosses(double y) {
            return Math.min(start.y, end.y) < y && y < Math.max(start.y, end.y);
        }
    }

    // Between consecutive vertex heights, the filled spans of a polygon are trapezoids.
    // Tessellate the union so a pixel shared by several pairs receives the chosen alpha once.
    static List<Quad> quads(Area mask) {
        var heights = new TreeSet<Double>();
        var edges = new ArrayList<Edge>();
        Point2D.Double start = null;
        Point2D.Double previous = null;
        double[] coordinates = new double[6];
        for (var path = mask.getPathIterator(null); !path.isDone(); path.next()) {
            int segment = path.currentSegment(coordinates);
            var point = new Point2D.Double(coordinates[0], coordinates[1]);
            if (segment == PathIterator.SEG_MOVETO) {
                start = point;
                previous = point;
                heights.add(point.y);
                continue;
            }
            if (segment == PathIterator.SEG_CLOSE) point = start;
            if (point.y != previous.y) edges.add(new Edge(previous, point));
            heights.add(point.y);
            previous = point;
        }

        var quads = new ArrayList<Quad>();
        var levels = new ArrayList<>(heights);
        for (int index = 1; index < levels.size(); index++) {
            double bottom = levels.get(index - 1);
            double top = levels.get(index);
            if (top - bottom < 1e-8) continue;
            double middle = (bottom + top) / 2;
            var crossings = edges.stream().filter(edge -> edge.crosses(middle))
                    .sorted(Comparator.comparingDouble(edge -> edge.xAt(middle))).toList();
            for (int pair = 1; pair < crossings.size(); pair += 2) {
                Edge left = crossings.get(pair - 1);
                Edge right = crossings.get(pair);
                quads.add(new Quad(new Point2D.Double(left.xAt(bottom), bottom),
                        new Point2D.Double(right.xAt(bottom), bottom),
                        new Point2D.Double(right.xAt(top), top),
                        new Point2D.Double(left.xAt(top), top)));
            }
        }
        return quads;
    }

    private BlazeOverlapMask() {}
}
