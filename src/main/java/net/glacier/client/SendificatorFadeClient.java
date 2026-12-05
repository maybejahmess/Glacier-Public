package net.glacier.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Client-only render state for the Sendificator's cube dissolve/rebuild animation. */
public final class SendificatorFadeClient {
    private static final Map<Integer, FadeState> FADES = new HashMap<>();
    private static final Map<Integer, SourceOutlineState> SOURCE_OUTLINES = new HashMap<>();
    private static final Map<Integer, SourceOutlineState> DESTINATION_OUTLINES = new HashMap<>();
    private static final Map<Integer, SnapState> SENDIFICATOR_SNAPS = new HashMap<>();

    private SendificatorFadeClient() {
    }

    public static void begin(int entityId, boolean fadeIn, int durationTicks, int sourceOutlineTicks,
                             Vector3d destination, int destinationOutlineTicks,
                             AxisAlignedBB sourceOutlineBox, AxisAlignedBB destinationOutlineBox,
                             float outlineYaw, float outlinePitch) {
        Minecraft minecraft = Minecraft.getInstance();
        long startTick = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        int fadeTicks = Math.max(1, durationTicks);
        FADES.put(entityId, new FadeState(startTick, fadeTicks, fadeIn));

        // A normal large entity move is interpolated by Minecraft's client packet handler, which makes
        // a Sendificator teleport look like the cube is being dragged through space.  On the arrival
        // packet, snap the local cube to the target immediately and briefly mark it so the following
        // vanilla move/teleport packet is also applied as an instant snap instead of a lerp.
        if (fadeIn && destination != null && minecraft.level != null) {
            net.minecraft.entity.Entity entity = minecraft.level.getEntity(entityId);
            if (entity instanceof Cube) {
                snapEntity(entity, destination.x, destination.y, destination.z, entity.yRot, entity.xRot);
                SENDIFICATOR_SNAPS.put(entityId, new SnapState(destination, startTick + Math.max(8, fadeTicks + 2)));
            }
        }

        if (!fadeIn && minecraft.level != null) {
            net.minecraft.entity.Entity entity = minecraft.level.getEntity(entityId);
            if (entity instanceof Cube) {
                AxisAlignedBB localBox = entity.getBoundingBox();
                AxisAlignedBB box = sourceOutlineBox != null ? sourceOutlineBox : localBox;
                float modelYaw = sourceOutlineBox != null ? outlineYaw : entity.yRot;
                float modelPitch = sourceOutlineBox != null ? outlinePitch : entity.xRot;
                if (sourceOutlineTicks > 0) {
                    SOURCE_OUTLINES.put(entityId, new SourceOutlineState(
                            new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ),
                            startTick, fadeTicks, Math.max(fadeTicks + 1, sourceOutlineTicks), modelYaw, modelPitch));
                }

                if (destination != null && destinationOutlineTicks > 0) {
                    AxisAlignedBB target = destinationOutlineBox;
                    if (target == null) {
                        Vector3d current = entity.position();
                        double dx = destination.x - current.x;
                        double dy = destination.y - current.y;
                        double dz = destination.z - current.z;
                        target = new AxisAlignedBB(
                                localBox.minX + dx, localBox.minY + dy, localBox.minZ + dz,
                                localBox.maxX + dx, localBox.maxY + dy, localBox.maxZ + dz);
                    }
                    DESTINATION_OUTLINES.put(entityId, new SourceOutlineState(
                            target, startTick, 2, Math.max(3, destinationOutlineTicks), modelYaw, modelPitch));
                }
            }
        }
        cleanup(startTick);
    }

    public static boolean isFading(Cube cube) {
        return cube != null && isFading(cube.getId());
    }

    public static boolean isFading(int entityId) {
        FadeState state = FADES.get(entityId);
        if (state == null) return false;
        Minecraft minecraft = Minecraft.getInstance();
        long now = minecraft.level == null ? state.startTick : minecraft.level.getGameTime();
        if (now > state.startTick + state.durationTicks + 2L) {
            FADES.remove(entityId);
            return false;
        }
        return true;
    }

    public static float getAlpha(Cube cube, float partialTicks) {
        if (cube == null) return 1.0F;
        FadeState state = FADES.get(cube.getId());
        if (state == null) return 1.0F;

        Minecraft minecraft = Minecraft.getInstance();
        double now = (minecraft.level == null ? state.startTick : minecraft.level.getGameTime())
                + MathHelper.clamp(partialTicks, 0.0F, 1.0F);
        float progress = MathHelper.clamp((float) ((now - state.startTick) / state.durationTicks), 0.0F, 1.0F);
        float alpha = state.fadeIn ? progress : 1.0F - progress;

        if (progress >= 1.0F && state.fadeIn) {
            FADES.remove(cube.getId());
            return 1.0F;
        }
        return MathHelper.clamp(alpha, 0.0F, 1.0F);
    }

    public static boolean shouldSnapMovement(net.minecraft.entity.Entity entity) {
        if (!(entity instanceof Cube)) return false;
        SnapState state = SENDIFICATOR_SNAPS.get(entity.getId());
        if (state == null) return false;
        Minecraft minecraft = Minecraft.getInstance();
        long now = minecraft.level == null ? state.expiresAtTick : minecraft.level.getGameTime();
        if (now > state.expiresAtTick) {
            SENDIFICATOR_SNAPS.remove(entity.getId());
            return false;
        }
        return true;
    }

    public static void snapMovement(net.minecraft.entity.Entity entity,
                                    double x, double y, double z, float yaw, float pitch) {
        if (entity == null) return;
        snapEntity(entity, x, y, z, yaw, pitch);
        // Only the first vanilla position/teleport packet after a Sendificator send needs to be
        // forced to the target.  Keeping this armed for several ticks would also snap the cube's
        // ordinary post-teleport falling/movement packets and make physics look stepped/frozen.
        SENDIFICATOR_SNAPS.remove(entity.getId());
    }

    private static void snapEntity(net.minecraft.entity.Entity entity,
                                   double x, double y, double z, float yaw, float pitch) {
        entity.setPos(x, y, z);
        entity.xo = x;
        entity.yo = y;
        entity.zo = z;
        entity.xOld = x;
        entity.yOld = y;
        entity.zOld = z;
        entity.yRot = yaw;
        entity.yRotO = yaw;
        entity.xRot = pitch;
        entity.xRotO = pitch;
        if (entity instanceof Cube) {
            Cube cube = (Cube) entity;
            cube.yBodyRot = yaw;
            cube.yBodyRotO = yaw;
            cube.yHeadRot = yaw;
            cube.yHeadRotO = yaw;
            cube.setDeltaMovement(Vector3d.ZERO);
            cube.fallDistance = 0.0F;
        }
    }

    public static List<SourceOutline> getSourceOutlines(float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        long baseTick = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        double now = baseTick + MathHelper.clamp(partialTicks, 0.0F, 1.0F);
        List<SourceOutline> result = new ArrayList<>();

        Iterator<Map.Entry<Integer, SourceOutlineState>> iterator = SOURCE_OUTLINES.entrySet().iterator();
        while (iterator.hasNext()) {
            SourceOutlineState state = iterator.next().getValue();
            float alpha = getOutlineAlpha(state, now);
            if (alpha < 0.0F) {
                iterator.remove();
                continue;
            }
            if (alpha > 0.01F) result.add(new SourceOutline(state.box, alpha, state.yaw, state.pitch));
        }

        Iterator<Map.Entry<Integer, SourceOutlineState>> destinationIterator = DESTINATION_OUTLINES.entrySet().iterator();
        while (destinationIterator.hasNext()) {
            SourceOutlineState state = destinationIterator.next().getValue();
            float alpha = getOutlineAlpha(state, now);
            if (alpha < 0.0F) {
                destinationIterator.remove();
                continue;
            }
            if (alpha > 0.01F) result.add(new SourceOutline(state.box, alpha, state.yaw, state.pitch));
        }
        return result;
    }

    private static float getOutlineAlpha(SourceOutlineState state, double now) {
        double age = now - state.startTick;
        if (age < 0.0D) age = 0.0D;
        if (age >= state.totalTicks) return -1.0F;

        if (age <= state.riseTicks) {
            float progress = MathHelper.clamp((float) (age / Math.max(1, state.riseTicks)), 0.0F, 1.0F);
            return 0.20F + progress * 0.70F;
        }

        double tailTicks = Math.max(1.0D, state.totalTicks - state.riseTicks);
        float progress = MathHelper.clamp((float) ((age - state.riseTicks) / tailTicks), 0.0F, 1.0F);
        return (1.0F - progress) * 0.90F;
    }

    private static void cleanup(long now) {
        Iterator<Map.Entry<Integer, FadeState>> iterator = FADES.entrySet().iterator();
        while (iterator.hasNext()) {
            FadeState state = iterator.next().getValue();
            if (now > state.startTick + state.durationTicks + 40L) {
                iterator.remove();
            }
        }

        Iterator<Map.Entry<Integer, SourceOutlineState>> outlineIterator = SOURCE_OUTLINES.entrySet().iterator();
        while (outlineIterator.hasNext()) {
            SourceOutlineState state = outlineIterator.next().getValue();
            if (now > state.startTick + state.totalTicks + 40L) {
                outlineIterator.remove();
            }
        }

        Iterator<Map.Entry<Integer, SourceOutlineState>> destinationIterator = DESTINATION_OUTLINES.entrySet().iterator();
        while (destinationIterator.hasNext()) {
            SourceOutlineState state = destinationIterator.next().getValue();
            if (now > state.startTick + state.totalTicks + 40L) {
                destinationIterator.remove();
            }
        }

        Iterator<Map.Entry<Integer, SnapState>> snapIterator = SENDIFICATOR_SNAPS.entrySet().iterator();
        while (snapIterator.hasNext()) {
            if (now > snapIterator.next().getValue().expiresAtTick) snapIterator.remove();
        }
    }

    public static final class SourceOutline {
        private final AxisAlignedBB box;
        private final float alpha;
        private final float yaw;
        private final float pitch;

        private SourceOutline(AxisAlignedBB box, float alpha, float yaw, float pitch) {
            this.box = box;
            this.alpha = alpha;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public AxisAlignedBB getBox() {
            return this.box;
        }

        public float getAlpha() {
            return this.alpha;
        }

        public float getYaw() {
            return this.yaw;
        }

        public float getPitch() {
            return this.pitch;
        }
    }

    private static final class SourceOutlineState {
        private final AxisAlignedBB box;
        private final long startTick;
        private final int riseTicks;
        private final int totalTicks;
        private final float yaw;
        private final float pitch;

        private SourceOutlineState(AxisAlignedBB box, long startTick, int riseTicks, int totalTicks,
                                   float yaw, float pitch) {
            this.box = box;
            this.startTick = startTick;
            this.riseTicks = Math.max(1, riseTicks);
            this.totalTicks = Math.max(this.riseTicks + 1, totalTicks);
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    private static final class SnapState {
        private final Vector3d destination;
        private final long expiresAtTick;

        private SnapState(Vector3d destination, long expiresAtTick) {
            this.destination = destination;
            this.expiresAtTick = expiresAtTick;
        }
    }

    private static final class FadeState {
        private final long startTick;
        private final int durationTicks;
        private final boolean fadeIn;

        private FadeState(long startTick, int durationTicks, boolean fadeIn) {
            this.startTick = startTick;
            this.durationTicks = durationTicks;
            this.fadeIn = fadeIn;
        }
    }
}
