package net.glacier.event;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.BlockInit;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.block.BlockState;
import net.minecraft.state.BooleanProperty;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.OrbitCube;
import net.portalmod.common.sorted.gel.AbstractGelBlock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Anchors released Cubes to the exact Adhesion Gel face their model body touches. */
public final class CubeAdhesionGelHandler {
    private static final double CONTACT_TOLERANCE = 0.018D;
    private static final double FACE_THICKNESS = 0.035D;
    private static final String NBT_STUCK = "GlacierAdhesionCubeStuck";
    private static final String NBT_ORIGINAL_NO_GRAVITY = "GlacierAdhesionOriginalNoGravity";
    private static final Map<Cube, StuckState> STUCK =
            Collections.synchronizedMap(new WeakHashMap<>());

    private CubeAdhesionGelHandler() {
    }

    public static void tick(Cube cube) {
        if (cube == null || cube.level == null || cube.level.isClientSide || !cube.isAlive()) return;

        if (cube.isPassenger() || OrbitCube.isAuthoritativelyOwnedOrbitingEntity(cube) || cube.isFizzling()
                || CubeLockdown.isPositionLocked(cube)
                || IcePickConfig.ignoresGels(cube)) {
            release(cube);
            return;
        }

        Direction contact = findTouchingFace(cube);
        StuckState state = STUCK.get(cube);
        if (contact == null) {
            release(cube);
            return;
        }

        if (state == null) {
            boolean restoredState = cube.getPersistentData().getBoolean(NBT_STUCK);
            boolean originalNoGravity = restoredState
                    ? cube.getPersistentData().getBoolean(NBT_ORIGINAL_NO_GRAVITY)
                    : cube.isNoGravity();
            state = new StuckState(cube.position(), originalNoGravity);
            STUCK.put(cube, state);
            cube.getPersistentData().putBoolean(NBT_STUCK, true);
            cube.getPersistentData().putBoolean(NBT_ORIGINAL_NO_GRAVITY, originalNoGravity);
        }

        // Keep the entity's gravity direction/camera semantics untouched.
        cube.setNoGravity(true);
        cube.setPos(state.anchor.x, state.anchor.y, state.anchor.z);
        cube.setDeltaMovement(Vector3d.ZERO);
        ZeroGravityInertiaState.clear(cube);
        cube.fallDistance = 0.0F;
        cube.hasImpulse = true;
    }

    /** Gives an external motion controller ownership of a Cube without letting Adhesion Gel's temporary no-gravity state leak into that. */
    public static void releaseForExternalControl(Cube cube) {
        release(cube);
    }

    private static void release(Cube cube) {
        StuckState state = STUCK.remove(cube);
        boolean persisted = cube != null && cube.getPersistentData().getBoolean(NBT_STUCK);
        if (cube == null || (state == null && !persisted)) return;

        boolean originalNoGravity = state != null
                ? state.originalNoGravity
                : cube.getPersistentData().getBoolean(NBT_ORIGINAL_NO_GRAVITY);
        cube.setNoGravity(IcePickConfig.isZeroGravity(cube) || originalNoGravity);
        cube.getPersistentData().remove(NBT_STUCK);
        cube.getPersistentData().remove(NBT_ORIGINAL_NO_GRAVITY);
        cube.fallDistance = 0.0F;
        cube.hasImpulse = true;
    }

    private static Direction findTouchingFace(Cube cube) {
        AxisAlignedBB bounds = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        if (bounds == null) return null;
        AxisAlignedBB query = bounds.inflate(CONTACT_TOLERANCE + FACE_THICKNESS);
        int minX = MathHelper.floor(query.minX);
        int minY = MathHelper.floor(query.minY);
        int minZ = MathHelper.floor(query.minZ);
        int maxX = MathHelper.floor(query.maxX);
        int maxY = MathHelper.floor(query.maxY);
        int maxZ = MathHelper.floor(query.maxZ);

        Direction best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockState blockState = cube.level.getBlockState(pos);
            if (blockState.getBlock() != BlockInit.ADHESION_GEL.get()) continue;
            for (Direction direction : Direction.values()) {
                BooleanProperty property = AbstractGelBlock.STATES.get(direction);
                if (property == null || !blockState.getValue(property)) continue;
                AxisAlignedBB face = faceBox(pos, direction);
                if (!ModelCubeCollisionResolver.isPhysicalBodyTouching(cube, face, CONTACT_TOLERANCE)) continue;
                double distance = cube.position().distanceTo(face.getCenter());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = direction;
                }
            }
        }
        return best;
    }

    private static AxisAlignedBB faceBox(BlockPos pos, Direction direction) {
        double minX = pos.getX();
        double minY = pos.getY();
        double minZ = pos.getZ();
        double maxX = minX + 1.0D;
        double maxY = minY + 1.0D;
        double maxZ = minZ + 1.0D;
        switch (direction) {
            case DOWN: maxY = minY + FACE_THICKNESS; break;
            case UP: minY = maxY - FACE_THICKNESS; break;
            case NORTH: maxZ = minZ + FACE_THICKNESS; break;
            case SOUTH: minZ = maxZ - FACE_THICKNESS; break;
            case WEST: maxX = minX + FACE_THICKNESS; break;
            case EAST: minX = maxX - FACE_THICKNESS; break;
        }
        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static final class StuckState {
        private final Vector3d anchor;
        private final boolean originalNoGravity;

        private StuckState(Vector3d anchor, boolean originalNoGravity) {
            this.anchor = anchor;
            this.originalNoGravity = originalNoGravity;
        }
    }
}
