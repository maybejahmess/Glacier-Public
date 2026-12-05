package net.glacier.util;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.nbt.CompoundNBT;

import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.tileentity.TileEntity;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import net.portalmod.common.sorted.cubedropper.CubeDropperBlock;

/** Resolves the actual 2x2x2 PortalMod Cube Dropper chamber around an entity. */
public final class CubeDropperStateHelper {
    private static final int SEARCH_RADIUS = 3;
    private static final double CHAMBER_TOLERANCE = 0.08D;

    /** Explicit hidden-reserve ownership. */
    private static final String STOCKED_NBT = "GlacierDropperStocked";
    private static final String OWNER_X_NBT = "GlacierDropperOwnerX";
    private static final String OWNER_Y_NBT = "GlacierDropperOwnerY";
    private static final String OWNER_Z_NBT = "GlacierDropperOwnerZ";

    private CubeDropperStateHelper() {
    }

    public static boolean isInsideDropper(Entity entity) {
        return findContainingDropper(entity) != null;
    }

    /** Marks a freshly created closed-door entity as this dropper's one hidden reserve. */
    public static void markStocked(Entity entity, CubeDropperTileEntity dropper) {
        if (entity == null || dropper == null) return;
        CompoundNBT persistent = entity.getPersistentData();
        BlockPos owner = dropper.getBlockPos();
        persistent.putBoolean(STOCKED_NBT, true);
        persistent.putInt(OWNER_X_NBT, owner.getX());
        persistent.putInt(OWNER_Y_NBT, owner.getY());
        persistent.putInt(OWNER_Z_NBT, owner.getZ());
    }

    /** Once the doors open the reserve becomes an issued output and geometry takes over again. */
    public static void markReleased(Entity entity) {
        if (entity == null) return;
        CompoundNBT persistent = entity.getPersistentData();
        persistent.remove(STOCKED_NBT);
        persistent.remove(OWNER_X_NBT);
        persistent.remove(OWNER_Y_NBT);
        persistent.remove(OWNER_Z_NBT);
    }

    /** Converts exactly the explicitly stocked reserve(s) tracked by this dropper into released outputs. */
    public static void releaseTrackedStockedEntities(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return;
        ServerWorld server = (ServerWorld)level;
        for (UUID uuid : new ArrayList<>(dropper.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity != null && isExplicitlyStockedFor(entity, dropper)) markReleased(entity);
        }
    }

    public static boolean isInsideOpenDropper(Entity entity) {
        DropperState state = findContainingDropper(entity);
        return state != null && state.open;
    }

    public static CubeDropperTileEntity findDropper(World level, BlockPos clickedPos) {
        if (level == null || clickedPos == null) return null;
        BlockState state = level.getBlockState(clickedPos);
        if (!(state.getBlock() instanceof CubeDropperBlock)) return null;
        BlockPos mainPos = ((CubeDropperBlock)state.getBlock()).getMainPosition(state, clickedPos);
        TileEntity tile = level.getBlockEntity(mainPos);
        return tile instanceof CubeDropperTileEntity ? (CubeDropperTileEntity)tile : null;
    }

    private static DropperState findContainingDropper(Entity entity) {
        if (entity == null || entity.level == null) {
            return null;
        }

        // Ownership wins over geometry for a closed reserve.
        DropperState owned = findExplicitStockedDropper(entity);
        if (owned != null) return owned;

        World level = entity.level;
        BlockPos centerBlock = entity.blockPosition();
        Vector3d center = entity.getBoundingBox().getCenter();

        for (BlockPos pos : BlockPos.betweenClosed(
                centerBlock.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                centerBlock.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CubeDropperBlock)) {
                continue;
            }

            CubeDropperBlock dropper = (CubeDropperBlock)state.getBlock();
            BlockPos mainPos = dropper.getMainPosition(state, pos);
            AxisAlignedBB chamber = new AxisAlignedBB(
                    mainPos.getX(), mainPos.getY() - 1.0D, mainPos.getZ(),
                    mainPos.getX() + 2.0D, mainPos.getY() + 1.0D, mainPos.getZ() + 2.0D
            ).inflate(CHAMBER_TOLERANCE);

            if (!chamber.contains(center)) {
                continue;
            }

            BlockState mainState = level.getBlockState(mainPos);
            boolean open = mainState.getBlock() instanceof CubeDropperBlock
                    && mainState.hasProperty(CubeDropperBlock.OPEN)
                    && mainState.getValue(CubeDropperBlock.OPEN);
            return new DropperState(open);
        }

        return null;
    }


    private static boolean isExplicitlyStockedFor(Entity entity, CubeDropperTileEntity dropper) {
        if (entity == null || dropper == null) return false;
        CompoundNBT persistent = entity.getPersistentData();
        if (!persistent.getBoolean(STOCKED_NBT)
                || !persistent.contains(OWNER_X_NBT, 3)
                || !persistent.contains(OWNER_Y_NBT, 3)
                || !persistent.contains(OWNER_Z_NBT, 3)) return false;
        BlockPos owner = dropper.getBlockPos();
        return persistent.getInt(OWNER_X_NBT) == owner.getX()
                && persistent.getInt(OWNER_Y_NBT) == owner.getY()
                && persistent.getInt(OWNER_Z_NBT) == owner.getZ();
    }

    private static DropperState findExplicitStockedDropper(Entity entity) {
        CompoundNBT persistent = entity.getPersistentData();
        if (!persistent.getBoolean(STOCKED_NBT)
                || !persistent.contains(OWNER_X_NBT, 3)
                || !persistent.contains(OWNER_Y_NBT, 3)
                || !persistent.contains(OWNER_Z_NBT, 3)) return null;

        BlockPos owner = new BlockPos(
                persistent.getInt(OWNER_X_NBT),
                persistent.getInt(OWNER_Y_NBT),
                persistent.getInt(OWNER_Z_NBT));
        TileEntity tile = entity.level.getBlockEntity(owner);
        if (!(tile instanceof CubeDropperTileEntity)) return null;
        BlockState mainState = entity.level.getBlockState(owner);
        if (!(mainState.getBlock() instanceof CubeDropperBlock)) return null;
        boolean open = mainState.hasProperty(CubeDropperBlock.OPEN)
                && mainState.getValue(CubeDropperBlock.OPEN);
        return new DropperState(open);
    }

    private static final class DropperState {
        private final boolean open;

        private DropperState(boolean open) {
            this.open = open;
        }
    }
}
