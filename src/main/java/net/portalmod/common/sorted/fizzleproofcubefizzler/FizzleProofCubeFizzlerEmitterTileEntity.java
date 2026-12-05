package net.portalmod.common.sorted.fizzleproofcubefizzler;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.glacier.util.LocalIndicatorHelper;
import net.glacier.util.LinkageIndicatorHelper;
import net.glacier.init.BlockInit;
import net.portalmod.core.init.SoundInit;
import net.glacier.init.TileEntityTypeInit;
import net.portalmod.core.util.ModUtil;
import net.glacier.util.LinkedEmitterActiveMirror;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FizzleProofCubeFizzlerEmitterTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {

    public static final int MAX_DISTANCE = 16;

    public FizzleProofCubeFizzlerEmitterTileEntity() {
        super(TileEntityTypeInit.FIZZLE_PROOF_CUBE_FIZZLER_EMITTER.get());
    }

    @Override
    public void tick() {
        handleAntlineActivation();
    }

    private void handleAntlineActivation() {
        World world = this.level;
        BlockState state = this.getBlockState();
        BlockPos pos = this.getBlockPos();

        boolean activated = state.getValue(FizzleProofCubeFizzlerEmitterBlock.ACTIVE);
        Direction facing = state.getValue(FizzleProofCubeFizzlerEmitterBlock.FACING);
        Direction upDirection = ((FizzleProofCubeFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);

        int distance = this.distanceToOtherSide(facing, upDirection);

        Boolean linkageDesired = LinkageIndicatorHelper.getLinkedDesiredActive(world, this);

        // No other side or path is blocked.
        if (distance == 0) {
            return;
        }

        // Local indicators and linked indicators share PortalMod's normal AND semantics:
        // every connected power input must be active.  A powered Linkage Indicator
        // no longer overrides an unpowered ordinary indicator.
        IndicatorInfo indicatorInfo = LocalIndicatorHelper.checkLocalEmitterPair(world, pos, state, facing, distance, this);
        boolean hasAnyIndicator = indicatorInfo.hasIndicators || linkageDesired != null;
        boolean allIndicatorsActivated = (!indicatorInfo.hasIndicators || indicatorInfo.allIndicatorsActivated)
                && (linkageDesired == null || linkageDesired.booleanValue());
        if (hasAnyIndicator) {
            if (allIndicatorsActivated != activated) {
                this.setActive(allIndicatorsActivated, distance, facing, upDirection);
            }
            return;
        }

        // No indicators.
        if (!activated) {
            this.setActive(true, distance, facing, upDirection);
        }
    }

    // Activate both emitters and change field.
    public void setActive(boolean active, int distance, Direction facing, Direction upDirection) {
        if (distance > 0) {
            setField(active, distance, facing, upDirection);

            BlockPos oppositeEmitterPos = this.getBlockPos().relative(facing, distance);
            BlockState oppositeEmitterState = this.level.getBlockState(oppositeEmitterPos);

            SoundEvent soundEvent = active ? SoundInit.FIZZLER_ACTIVATE.get() : SoundInit.FIZZLER_DEACTIVATE.get();
            float pitch = (ModUtil.randomSoundPitch() + 2) / 3; // 3x lower random pitch.
            this.level.playSound(null, this.getBlockPos().relative(facing, distance / 2), soundEvent, SoundCategory.BLOCKS, 1, pitch);

            ((FizzleProofCubeFizzlerEmitterBlock) oppositeEmitterState.getBlock()).setBlockStateValue(FizzleProofCubeFizzlerEmitterBlock.ACTIVE, active, oppositeEmitterState, this.level, oppositeEmitterPos);

            ((FizzleProofCubeFizzlerEmitterBlock) this.getBlockState().getBlock()).setBlockStateValue(FizzleProofCubeFizzlerEmitterBlock.ACTIVE, active, this.getBlockState(), this.level, this.getBlockPos());

            ((FizzleProofCubeFizzlerEmitterBlock) oppositeEmitterState.getBlock()).updateAllNeighbors(this.level, oppositeEmitterPos, oppositeEmitterState);
            ((FizzleProofCubeFizzlerEmitterBlock) this.getBlockState().getBlock()).updateAllNeighbors(this.level, this.getBlockPos(), this.getBlockState());
            LinkedEmitterActiveMirror.mirror(this, active, distance, facing, upDirection);
        }
    }

    public void setField(boolean active, int distance, Direction facing, Direction upDirection) {
        boolean rotated = this.getBlockState().getValue(FizzleProofCubeFizzlerEmitterBlock.ROTATED);
        for (int i = 1; i < distance; i++) {
            if (active) {
                BlockState fizzlerField = BlockInit.FIZZLE_PROOF_CUBE_FIZZLER_FIELD.get().defaultBlockState()
                        .setValue(FizzleProofCubeFizzlerFieldBlock.ROTATED, rotated)
                        .setValue(FizzleProofCubeFizzlerFieldBlock.AXIS, facing.getAxis());
                this.level.setBlock(this.getBlockPos().relative(facing, i), fizzlerField, 2);
                this.level.setBlock(this.getBlockPos().relative(facing, i).relative(upDirection), fizzlerField.setValue(FizzleProofCubeFizzlerFieldBlock.HALF, DoubleBlockHalf.UPPER), 2);
            } else {
                this.level.setBlock(this.getBlockPos().relative(facing, i), Blocks.AIR.defaultBlockState(), 2);
                this.level.setBlock(this.getBlockPos().relative(facing, i).relative(upDirection), Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    public int distanceToOtherSide(Direction direction, Direction upDirection) {
        for (int i = 1; i <= MAX_DISTANCE; i++) {
            BlockState lowerState = this.level.getBlockState(this.getBlockPos().relative(direction, i));
            BlockState upperState = this.level.getBlockState(this.getBlockPos().relative(direction, i).relative(upDirection));

            if (this.isOtherSide(lowerState, direction, false) && this.isOtherSide(upperState, direction, true)) {
                return i;
            }

            if (this.isBlockingField(lowerState, direction, false) || this.isBlockingField(upperState, direction, true)) {
                return 0;
            }
        }

        return 0;
    }

    public boolean isBlockingField(BlockState state, Direction direction, boolean upper) {
        if (state.getBlock() instanceof FizzleProofCubeFizzlerFieldBlock) {
            return state.getValue(FizzleProofCubeFizzlerFieldBlock.AXIS) != direction.getAxis()
                    || upper != (state.getValue(FizzleProofCubeFizzlerFieldBlock.HALF) == DoubleBlockHalf.UPPER);
        }

        return !state.getMaterial().isReplaceable();
    }

    public boolean isOtherSide(BlockState state, Direction direction, boolean upper) {
        if (state.getBlock() instanceof FizzleProofCubeFizzlerEmitterBlock) {
            return state.getValue(FizzleProofCubeFizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && upper == (state.getValue(FizzleProofCubeFizzlerEmitterBlock.HALF) == DoubleBlockHalf.UPPER);
        }

        return false;
    }

    @Override
    public List<BlockPos> getIndicatorPositions(BlockState state, World world, BlockPos pos) {
        Direction up = ((FizzleProofCubeFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        Direction backwards = state.getValue(FizzleProofCubeFizzlerEmitterBlock.FACING).getOpposite();

        Vector3i perpendicular = up.getNormal().cross(backwards.getNormal());
        Direction side = Direction.fromNormal(perpendicular.getX(), perpendicular.getY(), perpendicular.getZ());

        return new ArrayList<>(Arrays.asList(
                pos.relative(side),
                pos.relative(side).relative(up),
                pos.relative(side.getOpposite()),
                pos.relative(side.getOpposite()).relative(up),
                pos.relative(backwards).relative(side),
                pos.relative(backwards).relative(side).relative(up),
                pos.relative(backwards).relative(side.getOpposite()),
                pos.relative(backwards).relative(side.getOpposite()).relative(up)
        ));
    }
}
