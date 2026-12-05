package net.glacier.collision;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Arbitrarily oriented collision box used by Glacier's model collision narrow phase. */
public final class OrientedCollisionBox {
    private static final double EPSILON = 1.0E-7D;
    private static final double AXIS_EPSILON = 1.0E-12D;
    private static final double AXIS_DUPLICATE_DOT = 1.0D - 1.0E-7D;
    private static final double SUPPORT_CONTACT_DEPTH = 0.10D;
    private static final double MIN_SUPPORT_FOOTPRINT = 1.0D / 64.0D;
    private static final double TANGENT_AXIS_SUPPORT_DOT = 1.0E-6D;
    private static final double SLICE_TARGET_THICKNESS = 1.0D / 32.0D;
    private static final double SLICE_PADDING = 1.0E-7D;
    private static final int MAX_AXIS_ALIGNED_SLICES = 96;

    private static final Vector3d WORLD_X = new Vector3d(1.0D, 0.0D, 0.0D);
    private static final Vector3d WORLD_Y = new Vector3d(0.0D, 1.0D, 0.0D);
    private static final Vector3d WORLD_Z = new Vector3d(0.0D, 0.0D, 1.0D);

    private final Vector3d center;
    private final double halfX;
    private final double halfY;
    private final double halfZ;
    private final Vector3d axisX;
    private final Vector3d axisY;
    private final Vector3d axisZ;

    /** DOWN-gravity compatibility constructor retained for old callers. */
    public OrientedCollisionBox(Vector3d center,
                                double halfX,
                                double halfY,
                                double halfZ,
                                double yawRadians) {
        this(
                center,
                halfX,
                halfY,
                halfZ,
                new Vector3d(Math.cos(yawRadians), 0.0D, Math.sin(yawRadians)),
                WORLD_Y,
                new Vector3d(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians))
        );
    }

    public OrientedCollisionBox(Vector3d center,
                                double halfX,
                                double halfY,
                                double halfZ,
                                Vector3d axisX,
                                Vector3d axisY,
                                Vector3d axisZ) {
        this.center = center;
        this.halfX = Math.max(0.0D, halfX);
        this.halfY = Math.max(0.0D, halfY);
        this.halfZ = Math.max(0.0D, halfZ);

        Vector3d safeY = normalizeOr(axisY, WORLD_Y);
        Vector3d safeX = reject(normalizeOr(axisX, WORLD_X), safeY);
        safeX = normalizeOr(safeX, perpendicularTo(safeY));
        Vector3d safeZ = normalizeOr(cross(safeX, safeY), WORLD_Z);

        // Preserve the authored handedness.
        Vector3d requestedZ = normalizeOr(axisZ, safeZ);
        if (safeZ.dot(requestedZ) < 0.0D) {
            safeZ = safeZ.scale(-1.0D);
        }

        this.axisX = safeX;
        this.axisY = safeY;
        this.axisZ = safeZ;
    }

    public Vector3d getCenter() {
        return center;
    }

    public Vector3d getAxisX() {
        return axisX;
    }

    public Vector3d getAxisY() {
        return axisY;
    }

    public Vector3d getAxisZ() {
        return axisZ;
    }

    public double getHalfX() { return halfX; }
    public double getHalfY() { return halfY; }
    public double getHalfZ() { return halfZ; }

    /** Returns the eight exact world-space corners of this oriented box. */
    public Vector3d[] getCorners() {
        Vector3d x = axisX.scale(halfX);
        Vector3d y = axisY.scale(halfY);
        Vector3d z = axisZ.scale(halfZ);
        return new Vector3d[]{
                center.subtract(x).subtract(y).subtract(z),
                center.add(x).subtract(y).subtract(z),
                center.add(x).add(y).subtract(z),
                center.subtract(x).add(y).subtract(z),
                center.subtract(x).subtract(y).add(z),
                center.add(x).subtract(y).add(z),
                center.add(x).add(y).add(z),
                center.subtract(x).add(y).add(z)
        };
    }

    public AxisAlignedBB getBounds() {
        double radiusX = projectionRadius(WORLD_X);
        double radiusY = projectionRadius(WORLD_Y);
        double radiusZ = projectionRadius(WORLD_Z);
        return new AxisAlignedBB(
                center.x - radiusX,
                center.y - radiusY,
                center.z - radiusZ,
                center.x + radiusX,
                center.y + radiusY,
                center.z + radiusZ
        );
    }

    /** Approximates this OBB with conservative world-axis AABB slices. */
    public List<AxisAlignedBB> toAxisAlignedSlices() {
        AxisAlignedBB bounds = getBounds();
        int upAxis = cardinalAxis(axisY);
        if (upAxis < 0 || (cardinalAxis(axisX) >= 0 && cardinalAxis(axisZ) >= 0)) {
            return Collections.singletonList(bounds);
        }

        int tangentA;
        int tangentB;
        switch (upAxis) {
            case 0:
                tangentA = 1;
                tangentB = 2;
                break;
            case 2:
                tangentA = 0;
                tangentB = 1;
                break;
            case 1:
            default:
                tangentA = 0;
                tangentB = 2;
                break;
        }

        List<Point2> polygon = crossSection(tangentA, tangentB);
        double spanA = span(polygon, true);
        double spanB = span(polygon, false);
        if (spanB > spanA) {
            int swap = tangentA;
            tangentA = tangentB;
            tangentB = swap;
            polygon = crossSection(tangentA, tangentB);
            spanA = span(polygon, true);
        }

        if (spanA <= EPSILON) {
            return Collections.singletonList(bounds);
        }

        double minA = minimum(polygon, true);
        double maxA = maximum(polygon, true);
        int sliceCount = Math.max(4, Math.min(
                MAX_AXIS_ALIGNED_SLICES,
                (int)Math.ceil((maxA - minA) / SLICE_TARGET_THICKNESS)
        ));

        List<AxisAlignedBB> result = new ArrayList<>(sliceCount);
        for (int i = 0; i < sliceCount; i++) {
            double slabMin = minA + (maxA - minA) * ((double)i / (double)sliceCount);
            double slabMax = minA + (maxA - minA) * ((double)(i + 1) / (double)sliceCount);
            List<Point2> clipped = clipAtA(polygon, slabMin, true);
            clipped = clipAtA(clipped, slabMax, false);
            if (clipped.isEmpty()) {
                continue;
            }

            double minB = minimum(clipped, false);
            double maxB = maximum(clipped, false);
            if (maxB - minB <= EPSILON) {
                continue;
            }
            result.add(sliceBox(
                    bounds,
                    tangentA,
                    tangentB,
                    slabMin - SLICE_PADDING,
                    slabMax + SLICE_PADDING,
                    minB - SLICE_PADDING,
                    maxB + SLICE_PADDING
            ));
        }

        return result.isEmpty() ? Collections.singletonList(bounds) : result;
    }

    private List<Point2> crossSection(int axisA, int axisB) {
        List<Point2> polygon = new ArrayList<>(4);
        polygon.add(projectCorner(1.0D, 1.0D, axisA, axisB));
        polygon.add(projectCorner(-1.0D, 1.0D, axisA, axisB));
        polygon.add(projectCorner(-1.0D, -1.0D, axisA, axisB));
        polygon.add(projectCorner(1.0D, -1.0D, axisA, axisB));
        return polygon;
    }

    private Point2 projectCorner(double xSign,
                                 double zSign,
                                 int axisA,
                                 int axisB) {
        Vector3d point = center
                .add(axisX.scale(xSign * halfX))
                .add(axisZ.scale(zSign * halfZ));
        return new Point2(component(point, axisA), component(point, axisB));
    }

    private static List<Point2> clipAtA(List<Point2> input,
                                         double boundary,
                                         boolean keepGreater) {
        if (input.isEmpty()) {
            return Collections.emptyList();
        }

        List<Point2> output = new ArrayList<>(input.size() + 2);
        Point2 previous = input.get(input.size() - 1);
        boolean previousInside = inside(previous.a, boundary, keepGreater);
        for (Point2 current : input) {
            boolean currentInside = inside(current.a, boundary, keepGreater);
            if (currentInside != previousInside) {
                output.add(intersectionAtA(previous, current, boundary));
            }
            if (currentInside) {
                output.add(current);
            }
            previous = current;
            previousInside = currentInside;
        }
        return output;
    }

    private static boolean inside(double value,
                                  double boundary,
                                  boolean keepGreater) {
        return keepGreater
                ? value >= boundary - SLICE_PADDING
                : value <= boundary + SLICE_PADDING;
    }

    private static Point2 intersectionAtA(Point2 first,
                                          Point2 second,
                                          double boundary) {
        double denominator = second.a - first.a;
        if (Math.abs(denominator) <= AXIS_EPSILON) {
            return new Point2(boundary, (first.b + second.b) * 0.5D);
        }
        double t = (boundary - first.a) / denominator;
        t = Math.max(0.0D, Math.min(1.0D, t));
        return new Point2(boundary, first.b + (second.b - first.b) * t);
    }

    private static AxisAlignedBB sliceBox(AxisAlignedBB bounds,
                                          int axisA,
                                          int axisB,
                                          double minA,
                                          double maxA,
                                          double minB,
                                          double maxB) {
        double[] min = {bounds.minX, bounds.minY, bounds.minZ};
        double[] max = {bounds.maxX, bounds.maxY, bounds.maxZ};
        min[axisA] = minA;
        max[axisA] = maxA;
        min[axisB] = minB;
        max[axisB] = maxB;
        return new AxisAlignedBB(
                min[0], min[1], min[2],
                max[0], max[1], max[2]
        );
    }

    private static int cardinalAxis(Vector3d axis) {
        if (axis == null) {
            return -1;
        }
        double x = Math.abs(axis.x);
        double y = Math.abs(axis.y);
        double z = Math.abs(axis.z);
        double largest = Math.max(x, Math.max(y, z));
        if (largest < 1.0D - 1.0E-6D) {
            return -1;
        }
        return x >= y && x >= z ? 0 : (y >= z ? 1 : 2);
    }

    private static double component(Vector3d vector, int axis) {
        switch (axis) {
            case 0:
                return vector.x;
            case 1:
                return vector.y;
            case 2:
            default:
                return vector.z;
        }
    }

    private static double span(List<Point2> points, boolean first) {
        return maximum(points, first) - minimum(points, first);
    }

    private static double minimum(List<Point2> points, boolean first) {
        double value = Double.POSITIVE_INFINITY;
        for (Point2 point : points) {
            value = Math.min(value, first ? point.a : point.b);
        }
        return value;
    }

    private static double maximum(List<Point2> points, boolean first) {
        double value = Double.NEGATIVE_INFINITY;
        for (Point2 point : points) {
            value = Math.max(value, first ? point.a : point.b);
        }
        return value;
    }

    private static final class Point2 {
        private final double a;
        private final double b;

        private Point2(double a, double b) {
            this.a = a;
            this.b = b;
        }
    }

    /** Returns the minimum separating translation for this OBB from an AABB. */
    public Vector3d getCorrectionFrom(AxisAlignedBB other) {
        if (other == null) {
            return null;
        }

        Vector3d otherCenter = other.getCenter();
        double otherHalfX = other.getXsize() * 0.5D;
        double otherHalfY = other.getYsize() * 0.5D;
        double otherHalfZ = other.getZsize() * 0.5D;

        List<Vector3d> axes = new ArrayList<>(15);
        addAxis(axes, WORLD_X);
        addAxis(axes, WORLD_Y);
        addAxis(axes, WORLD_Z);
        addAxis(axes, axisX);
        addAxis(axes, axisY);
        addAxis(axes, axisZ);

        Vector3d[] localAxes = {axisX, axisY, axisZ};
        Vector3d[] worldAxes = {WORLD_X, WORLD_Y, WORLD_Z};
        for (Vector3d localAxis : localAxes) {
            for (Vector3d worldAxis : worldAxes) {
                addAxis(axes, cross(localAxis, worldAxis));
            }
        }

        Vector3d delta = center.subtract(otherCenter);
        Vector3d best = null;
        double bestOverlap = Double.POSITIVE_INFINITY;

        for (Vector3d axis : axes) {
            double overlap = projectionRadius(axis)
                    + aabbProjectionRadius(axis, otherHalfX, otherHalfY, otherHalfZ)
                    - Math.abs(delta.dot(axis));
            if (overlap <= EPSILON) {
                return null;
            }
            if (overlap < bestOverlap) {
                double sign = delta.dot(axis) >= 0.0D ? 1.0D : -1.0D;
                best = axis.scale((overlap + EPSILON) * sign);
                bestOverlap = overlap;
            }
        }
        return best;
    }

    /** Returns the minimum separating translation for this OBB from another OBB. */
    public Vector3d getCorrectionFrom(OrientedCollisionBox other) {
        if (other == null) {
            return null;
        }

        List<Vector3d> axes = new ArrayList<>(15);
        Vector3d[] firstAxes = {axisX, axisY, axisZ};
        Vector3d[] secondAxes = {other.axisX, other.axisY, other.axisZ};
        for (Vector3d axis : firstAxes) {
            addAxis(axes, axis);
        }
        for (Vector3d axis : secondAxes) {
            addAxis(axes, axis);
        }
        for (Vector3d firstAxis : firstAxes) {
            for (Vector3d secondAxis : secondAxes) {
                addAxis(axes, cross(firstAxis, secondAxis));
            }
        }

        Vector3d delta = center.subtract(other.center);
        Vector3d best = null;
        double bestOverlap = Double.POSITIVE_INFINITY;

        for (Vector3d axis : axes) {
            double overlap = projectionRadius(axis)
                    + other.projectionRadius(axis)
                    - Math.abs(delta.dot(axis));
            if (overlap <= EPSILON) {
                return null;
            }
            if (overlap < bestOverlap) {
                double sign = delta.dot(axis) >= 0.0D ? 1.0D : -1.0D;
                best = axis.scale((overlap + EPSILON) * sign);
                bestOverlap = overlap;
            }
        }
        return best;
    }

    /** Returns a separating translation constrained to the plane tangent to the supplied gravity/support axis. */
    public Vector3d getTangentPlaneCorrectionFrom(AxisAlignedBB other,
                                                   Vector3d supportAxis) {
        if (other == null) {
            return null;
        }

        Vector3d support = normalizeOr(supportAxis, axisY);
        Vector3d otherCenter = other.getCenter();
        double otherHalfX = other.getXsize() * 0.5D;
        double otherHalfY = other.getYsize() * 0.5D;
        double otherHalfZ = other.getZsize() * 0.5D;

        List<Vector3d> axes = new ArrayList<>(15);
        addAxis(axes, WORLD_X);
        addAxis(axes, WORLD_Y);
        addAxis(axes, WORLD_Z);
        addAxis(axes, axisX);
        addAxis(axes, axisY);
        addAxis(axes, axisZ);

        Vector3d[] localAxes = {axisX, axisY, axisZ};
        Vector3d[] worldAxes = {WORLD_X, WORLD_Y, WORLD_Z};
        for (Vector3d localAxis : localAxes) {
            for (Vector3d worldAxis : worldAxes) {
                addAxis(axes, cross(localAxis, worldAxis));
            }
        }

        Vector3d delta = center.subtract(otherCenter);
        Vector3d best = null;
        double bestOverlap = Double.POSITIVE_INFINITY;
        for (Vector3d axis : axes) {
            double overlap = projectionRadius(axis)
                    + aabbProjectionRadius(axis, otherHalfX, otherHalfY, otherHalfZ)
                    - Math.abs(delta.dot(axis));
            if (overlap <= EPSILON) {
                return null;
            }
            if (Math.abs(axis.dot(support)) <= TANGENT_AXIS_SUPPORT_DOT
                    && overlap < bestOverlap) {
                double sign = delta.dot(axis) >= 0.0D ? 1.0D : -1.0D;
                best = axis.scale((overlap + EPSILON) * sign);
                bestOverlap = overlap;
            }
        }
        return best;
    }

    /** Uses this box's local gravity-up axis for stable floor/ceiling contact. */
    public Vector3d getSupportAwareCorrectionFrom(AxisAlignedBB other) {
        return getSupportAwareCorrectionFrom(other, axisY);
    }

    /** Support-aware OBB/AABB correction in an arbitrary gravity frame. */
    public Vector3d getSupportAwareCorrectionFrom(AxisAlignedBB other,
                                                   Vector3d supportAxis) {
        Vector3d correction = getCorrectionFrom(other);
        if (correction == null) {
            return null;
        }

        Vector3d support = normalizeOr(supportAxis, axisY);
        double overlap = overlapAlongAxis(other, support);
        if (!isShallowSupportOverlap(overlap, support, other)) {
            return correction;
        }
        if (!hasStableFootprint(other, support)) {
            return null;
        }

        double sign = center.subtract(other.getCenter()).dot(support) >= 0.0D
                ? 1.0D : -1.0D;
        return support.scale((overlap + EPSILON) * sign);
    }

    public Vector3d getSupportAwareCorrectionFrom(OrientedCollisionBox other) {
        return getSupportAwareCorrectionFrom(other, axisY);
    }

    public Vector3d getSupportAwareCorrectionFrom(OrientedCollisionBox other,
                                                   Vector3d supportAxis) {
        Vector3d correction = getCorrectionFrom(other);
        if (correction == null) {
            return null;
        }

        Vector3d support = normalizeOr(supportAxis, axisY);
        double overlap = overlapAlongAxis(other, support);
        if (!isShallowSupportOverlap(overlap, support, other)) {
            return correction;
        }
        if (!hasStableFootprint(other, support)) {
            return null;
        }

        double sign = center.subtract(other.center).dot(support) >= 0.0D
                ? 1.0D : -1.0D;
        return support.scale((overlap + EPSILON) * sign);
    }

    /** Rotation-contact compatibility method. */
    public Vector3d getHorizontalCorrectionFrom(AxisAlignedBB other) {
        return getTangentCorrectionFrom(other, axisY);
    }

    public Vector3d getHorizontalCorrectionFrom(OrientedCollisionBox other) {
        return getTangentCorrectionFrom(other, axisY);
    }

    public Vector3d getTangentCorrectionFrom(AxisAlignedBB other,
                                              Vector3d supportAxis) {
        Vector3d correction = getCorrectionFrom(other);
        if (correction == null) {
            return null;
        }
        Vector3d support = normalizeOr(supportAxis, axisY);
        double overlap = overlapAlongAxis(other, support);
        if (isShallowSupportOverlap(overlap, support, other)
                && hasStableFootprint(other, support)) {
            return null;
        }
        return correction;
    }

    public Vector3d getTangentCorrectionFrom(OrientedCollisionBox other,
                                              Vector3d supportAxis) {
        Vector3d correction = getCorrectionFrom(other);
        if (correction == null) {
            return null;
        }
        Vector3d support = normalizeOr(supportAxis, axisY);
        double overlap = overlapAlongAxis(other, support);
        if (isShallowSupportOverlap(overlap, support, other)
                && hasStableFootprint(other, support)) {
            return null;
        }
        return correction;
    }

    public boolean intersects(AxisAlignedBB other) {
        return getCorrectionFrom(other) != null;
    }

    public boolean intersects(OrientedCollisionBox other) {
        return getCorrectionFrom(other) != null;
    }

    /** True when this model box overlaps or is separated from the supplied AABB by no more than {@code tolerance}. */
    public boolean touches(AxisAlignedBB other, double tolerance) {
        if (other == null) {
            return false;
        }

        double allowedGap = Math.max(0.0D, tolerance);
        Vector3d otherCenter = other.getCenter();
        double otherHalfX = other.getXsize() * 0.5D;
        double otherHalfY = other.getYsize() * 0.5D;
        double otherHalfZ = other.getZsize() * 0.5D;

        List<Vector3d> axes = new ArrayList<>(15);
        addAxis(axes, WORLD_X);
        addAxis(axes, WORLD_Y);
        addAxis(axes, WORLD_Z);
        addAxis(axes, axisX);
        addAxis(axes, axisY);
        addAxis(axes, axisZ);

        Vector3d[] localAxes = {axisX, axisY, axisZ};
        Vector3d[] worldAxes = {WORLD_X, WORLD_Y, WORLD_Z};
        for (Vector3d localAxis : localAxes) {
            for (Vector3d worldAxis : worldAxes) {
                addAxis(axes, cross(localAxis, worldAxis));
            }
        }

        Vector3d delta = center.subtract(otherCenter);
        for (Vector3d axis : axes) {
            double separation = Math.abs(delta.dot(axis))
                    - projectionRadius(axis)
                    - aabbProjectionRadius(axis, otherHalfX, otherHalfY, otherHalfZ);
            if (separation > allowedGap + EPSILON) {
                return false;
            }
        }
        return true;
    }

    /** True when these two model boxes overlap or have at most the supplied world-space gap. */
    public boolean touches(OrientedCollisionBox other, double tolerance) {
        if (other == null) {
            return false;
        }

        double allowedGap = Math.max(0.0D, tolerance);
        List<Vector3d> axes = new ArrayList<>(15);
        Vector3d[] firstAxes = {axisX, axisY, axisZ};
        Vector3d[] secondAxes = {other.axisX, other.axisY, other.axisZ};
        for (Vector3d axis : firstAxes) {
            addAxis(axes, axis);
        }
        for (Vector3d axis : secondAxes) {
            addAxis(axes, axis);
        }
        for (Vector3d firstAxis : firstAxes) {
            for (Vector3d secondAxis : secondAxes) {
                addAxis(axes, cross(firstAxis, secondAxis));
            }
        }

        Vector3d delta = center.subtract(other.center);
        for (Vector3d axis : axes) {
            double separation = Math.abs(delta.dot(axis))
                    - projectionRadius(axis)
                    - other.projectionRadius(axis);
            if (separation > allowedGap + EPSILON) {
                return false;
            }
        }
        return true;
    }

    private boolean isShallowSupportOverlap(double overlap,
                                            Vector3d supportAxis,
                                            AxisAlignedBB other) {
        if (overlap <= EPSILON) {
            return false;
        }
        double otherRadius = aabbProjectionRadius(
                supportAxis,
                other.getXsize() * 0.5D,
                other.getYsize() * 0.5D,
                other.getZsize() * 0.5D
        );
        double thisRadius = projectionRadius(supportAxis);
        double contactDepth = Math.min(
                SUPPORT_CONTACT_DEPTH,
                Math.max(EPSILON, Math.min(thisRadius, otherRadius) * 0.5D)
        );
        return overlap <= contactDepth;
    }

    private boolean isShallowSupportOverlap(double overlap,
                                            Vector3d supportAxis,
                                            OrientedCollisionBox other) {
        if (overlap <= EPSILON) {
            return false;
        }
        double contactDepth = Math.min(
                SUPPORT_CONTACT_DEPTH,
                Math.max(EPSILON,
                        Math.min(projectionRadius(supportAxis),
                                other.projectionRadius(supportAxis)) * 0.5D)
        );
        return overlap <= contactDepth;
    }

    private boolean hasStableFootprint(AxisAlignedBB other,
                                       Vector3d supportAxis) {
        Vector3d[] tangents = tangentBasis(supportAxis);
        double otherHalfX = other.getXsize() * 0.5D;
        double otherHalfY = other.getYsize() * 0.5D;
        double otherHalfZ = other.getZsize() * 0.5D;
        Vector3d delta = center.subtract(other.getCenter());
        double threshold = scaledSupportFootprint();

        for (Vector3d tangent : tangents) {
            double overlap = projectionRadius(tangent)
                    + aabbProjectionRadius(tangent, otherHalfX, otherHalfY, otherHalfZ)
                    - Math.abs(delta.dot(tangent));
            if (overlap <= threshold) {
                return false;
            }
        }
        return true;
    }

    private boolean hasStableFootprint(OrientedCollisionBox other,
                                       Vector3d supportAxis) {
        Vector3d[] tangents = tangentBasis(supportAxis);
        Vector3d delta = center.subtract(other.center);
        double threshold = Math.min(scaledSupportFootprint(),
                other.scaledSupportFootprint());

        for (Vector3d tangent : tangents) {
            double overlap = projectionRadius(tangent)
                    + other.projectionRadius(tangent)
                    - Math.abs(delta.dot(tangent));
            if (overlap <= threshold) {
                return false;
            }
        }
        return true;
    }

    private double overlapAlongAxis(AxisAlignedBB other,
                                    Vector3d axis) {
        Vector3d normal = normalizeOr(axis, axisY);
        Vector3d delta = center.subtract(other.getCenter());
        return projectionRadius(normal)
                + aabbProjectionRadius(
                        normal,
                        other.getXsize() * 0.5D,
                        other.getYsize() * 0.5D,
                        other.getZsize() * 0.5D)
                - Math.abs(delta.dot(normal));
    }

    private double overlapAlongAxis(OrientedCollisionBox other,
                                    Vector3d axis) {
        Vector3d normal = normalizeOr(axis, axisY);
        return projectionRadius(normal)
                + other.projectionRadius(normal)
                - Math.abs(center.subtract(other.center).dot(normal));
    }

    private double scaledSupportFootprint() {
        return Math.min(MIN_SUPPORT_FOOTPRINT,
                Math.max(EPSILON, Math.min(halfX, halfZ) * 0.04D));
    }

    private double projectionRadius(Vector3d axis) {
        Vector3d normal = normalizeOr(axis, axisY);
        return Math.abs(normal.dot(axisX)) * halfX
                + Math.abs(normal.dot(axisY)) * halfY
                + Math.abs(normal.dot(axisZ)) * halfZ;
    }

    private static double aabbProjectionRadius(Vector3d axis,
                                               double halfX,
                                               double halfY,
                                               double halfZ) {
        return Math.abs(axis.x) * halfX
                + Math.abs(axis.y) * halfY
                + Math.abs(axis.z) * halfZ;
    }

    private static void addAxis(List<Vector3d> axes,
                                Vector3d candidate) {
        if (candidate == null || candidate.lengthSqr() <= AXIS_EPSILON) {
            return;
        }
        Vector3d normal = candidate.normalize();
        for (Vector3d existing : axes) {
            if (Math.abs(existing.dot(normal)) >= AXIS_DUPLICATE_DOT) {
                return;
            }
        }
        axes.add(normal);
    }

    private static Vector3d[] tangentBasis(Vector3d supportAxis) {
        Vector3d support = normalizeOr(supportAxis, WORLD_Y);
        Vector3d first = perpendicularTo(support);
        Vector3d second = normalizeOr(cross(support, first), WORLD_Z);
        return new Vector3d[]{first, second};
    }

    private static Vector3d perpendicularTo(Vector3d axis) {
        Vector3d normal = normalizeOr(axis, WORLD_Y);
        Vector3d reference = Math.abs(normal.y) < 0.75D ? WORLD_Y : WORLD_X;
        return normalizeOr(cross(reference, normal), WORLD_Z);
    }

    private static Vector3d reject(Vector3d vector,
                                   Vector3d axis) {
        return vector.subtract(axis.scale(vector.dot(axis)));
    }

    private static Vector3d normalizeOr(Vector3d vector,
                                        Vector3d fallback) {
        if (vector == null || vector.lengthSqr() <= AXIS_EPSILON) {
            return fallback;
        }
        return vector.normalize();
    }

    private static Vector3d cross(Vector3d first,
                                  Vector3d second) {
        return new Vector3d(
                first.y * second.z - first.z * second.y,
                first.z * second.x - first.x * second.z,
                first.x * second.y - first.y * second.x
        );
    }
}
