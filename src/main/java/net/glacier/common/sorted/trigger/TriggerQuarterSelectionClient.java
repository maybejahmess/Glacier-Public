package net.glacier.common.sorted.trigger;

import net.glacier.network.ClipbrushNetwork;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;

/** Client companion for PortalMod's native Trigger selector, including numbered boundaries. */
public final class TriggerQuarterSelectionClient {
    private static final int MAX_Q = 63 * 4, MAX_SIZE_Q = 63 * 4;
    private static TriggerTileEntity selected;
    private static int sx, sy, sz, ex, ey, ez;
    private static boolean candidate, second;
    private static int pendingBoundaryIndex, boundaryIndex;

    private TriggerQuarterSelectionClient() {}

    public static void setPendingBoundaryIndex(int index) { pendingBoundaryIndex = Math.max(0, Math.min(5, index)); }
    public static void start(TriggerTileEntity trigger) {
        selected = trigger; boundaryIndex = pendingBoundaryIndex; pendingBoundaryIndex = 0;
        candidate = false; second = false;
    }
    public static void stop() { selected = null; boundaryIndex = 0; candidate = false; second = false; }
    public static TriggerTileEntity selected() { return selected; }
    public static boolean active() { return selected != null; }
    public static int boundaryIndex() { return boundaryIndex; }

    public static void update(int x, int y, int z) {
        if (selected == null || selected.isRemoved()) { stop(); return; }
        x = c(x, -MAX_Q, MAX_Q); y = c(y, -MAX_Q, MAX_Q); z = c(z, -MAX_Q, MAX_Q);
        if (second) {
            ex = c(x, Math.max(-MAX_Q, sx - MAX_SIZE_Q), Math.min(MAX_Q, sx + MAX_SIZE_Q));
            ey = c(y, Math.max(-MAX_Q, sy - MAX_SIZE_Q), Math.min(MAX_Q, sy + MAX_SIZE_Q));
            ez = c(z, Math.max(-MAX_Q, sz - MAX_SIZE_Q), Math.min(MAX_Q, sz + MAX_SIZE_Q));
        } else {
            sx = x; sy = y; sz = z; ex = x; ey = y; ez = z;
        }
        candidate = true;
    }

    /** @return true when this was the second confirm and native packet should be suppressed. */
    public static boolean confirm() {
        if (selected == null || !candidate) return false;
        if (!second) { second = true; ex = sx; ey = sy; ez = sz; return false; }
        ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.EndTriggerSelectionPacket(
                selected.getBlockPos(), boundaryIndex, sx, sy, sz, ex, ey, ez));
        return true;
    }

    public static AxisAlignedBB box() {
        if (!candidate) return null;
        int x = second ? ex : sx, y = second ? ey : sy, z = second ? ez : sz;
        return new AxisAlignedBB(Math.min(sx, x) / 4.0D, Math.min(sy, y) / 4.0D, Math.min(sz, z) / 4.0D,
                Math.max(sx, x) / 4.0D + 1.0D, Math.max(sy, y) / 4.0D + 1.0D, Math.max(sz, z) / 4.0D + 1.0D);
    }
    public static boolean fractional() {
        return candidate && (((sx | sy | sz | (second ? ex : sx) | (second ? ey : sy) | (second ? ez : sz)) & 3) != 0);
    }
    private static int c(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
}
