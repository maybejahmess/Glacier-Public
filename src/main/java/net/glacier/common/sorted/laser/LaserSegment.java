package net.glacier.common.sorted.laser;

import net.minecraft.util.math.vector.Vector3d;

public class LaserSegment {
    public static final int DEFAULT_RED = 0xFF0000;

    private final Vector3d start;
    private final Vector3d end;
    private final int colorRgb;
    private final boolean fadeAtEnd;

    public LaserSegment(Vector3d start, Vector3d end) {
        this(start, end, DEFAULT_RED, false);
    }

    public LaserSegment(Vector3d start, Vector3d end, int colorRgb) {
        this(start, end, colorRgb, false);
    }

    public LaserSegment(Vector3d start, Vector3d end, int colorRgb, boolean fadeAtEnd) {
        this.start = start;
        this.end = end;
        this.colorRgb = colorRgb & 0xFFFFFF;
        this.fadeAtEnd = fadeAtEnd;
    }

    public Vector3d getStart() {
        return start;
    }

    public Vector3d getEnd() {
        return end;
    }

    public int getColorRgb() {
        return colorRgb;
    }

    public boolean shouldFadeAtEnd() {
        return fadeAtEnd;
    }

    public double length() {
        return start.distanceTo(end);
    }
}
