package net.glacier.common.sorted.trigger;

import net.minecraft.util.math.AxisAlignedBB;

/** Extra quarter-grid/multi-boundary state attached to PortalMod's TriggerTileEntity. */
public interface TriggerQuarterFieldAccess {
    int MAX_BOUNDARIES = 6;

    int glacier$getBoundaryCount();
    void glacier$setBoundaryCount(int count);

    void glacier$setQuarterField(int boundary, int sx, int sy, int sz, int ex, int ey, int ez);
    int[] glacier$getQuarterField(int boundary);
    boolean glacier$hasField(int boundary);
    boolean glacier$hasFractionalField(int boundary);
    AxisAlignedBB glacier$getField(int boundary);
    /** 0=players, 1=mobs, 2=portals. */
    int glacier$getBoundaryMode(int boundary);
    void glacier$setBoundaryMode(int boundary, int mode);

    default void glacier$setQuarterField(int sx, int sy, int sz, int ex, int ey, int ez) {
        glacier$setQuarterField(0, sx, sy, sz, ex, ey, ez);
    }
    default int[] glacier$getQuarterField() { return glacier$getQuarterField(0); }
    default boolean glacier$hasFractionalField() {
        for (int i = 0; i < glacier$getBoundaryCount(); i++) if (glacier$hasFractionalField(i)) return true;
        return false;
    }
}
