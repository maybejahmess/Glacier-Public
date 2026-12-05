package net.portalmod.common.sorted.dyeablefizzler;

import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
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
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;
import net.glacier.util.LinkedEmitterActiveMirror;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DyeableFizzlerEmitterTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    public static final int MAX_DISTANCE = 16;

    private boolean fizzleMatchingColor = true;

    public DyeableFizzlerEmitterTileEntity() {
        super(TileEntityTypeInit.DYEABLE_FIZZLER_EMITTER.get());
    }

    public boolean fizzlesMatchingColor() {
        return fizzleMatchingColor;
    }

    public void setFizzleMode(boolean fizzleMatchingColor) {
        this.fizzleMatchingColor = fizzleMatchingColor;
        setChanged();
    }

    public boolean toggleFizzleModeByWrench() {
        boolean nextMode = !this.fizzlesMatchingColor();
        this.setFizzleModeForWholeEmitter(nextMode);
        return nextMode;
    }

    /** Sets one mode for every controller record belonging to this complete two-ended, two-high emitter. */
    public void setFizzleModeForWholeEmitter(boolean fizzleMatchingColor) {
        this.setFizzleMode(fizzleMatchingColor);

        World world = this.level;
        if (world == null || world.isClientSide) return;

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) return;

        DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        BlockPos mainPos = emitter.getMainPosition(state, this.getBlockPos());
        BlockState mainState = world.getBlockState(mainPos);
        if (!(mainState.getBlock() instanceof DyeableFizzlerEmitterBlock)) return;

        syncLegacyControllerAt(mainPos, mainState, fizzleMatchingColor);

        Direction facing = mainState.getValue(DyeableFizzlerEmitterBlock.FACING);
        Direction upDirection = emitter.getUpperDirection(mainState);
        int distance = distanceToOtherSideFrom(mainPos, mainState, facing, upDirection);
        if (distance > 0) {
            BlockPos oppositeMainPos = mainPos.relative(facing, distance);
            BlockState oppositeState = world.getBlockState(oppositeMainPos);
            syncLegacyControllerAt(oppositeMainPos, oppositeState, fizzleMatchingColor);
        }
    }

    private void syncLegacyControllerAt(BlockPos pos, BlockState state, boolean mode) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) return;

        DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        BlockPos mainPos = emitter.getMainPosition(state, pos);
        BlockState mainState = this.level.getBlockState(mainPos);

        setModeOnTile(this.level.getBlockEntity(mainPos), mode);

        if (mainState.getBlock() instanceof DyeableFizzlerEmitterBlock) {
            Direction up = ((DyeableFizzlerEmitterBlock) mainState.getBlock()).getUpperDirection(mainState);
            setModeOnTile(this.level.getBlockEntity(mainPos.relative(up)), mode);
        }
    }

    private void setModeOnTile(TileEntity tileEntity, boolean mode) {
        if (tileEntity instanceof DyeableFizzlerEmitterTileEntity && tileEntity != this) {
            ((DyeableFizzlerEmitterTileEntity) tileEntity).setFizzleMode(mode);
        }
    }


    @Override
    public CompoundNBT save(CompoundNBT tag) {
        tag.putBoolean("FizzleMatchingColor", fizzleMatchingColor);
        return super.save(tag);
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.fizzleMatchingColor = !tag.contains("FizzleMatchingColor") || tag.getBoolean("FizzleMatchingColor");
    }

    @Override
    public void tick() {
        if (!isCanonicalController()) return;
        handleAntlineActivation();
    }

    private boolean isCanonicalController() {
        if (this.level == null) return false;

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) return false;

        DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        return state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                && state.getValue(DyeableFizzlerEmitterBlock.FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE
                && emitter.getMainPosition(state, this.getBlockPos()).equals(this.getBlockPos());
    }

    private void handleAntlineActivation() {
        World world = this.level;
        if (world == null || world.isClientSide) return;

        BlockState state = this.getBlockState();
        BlockPos pos = this.getBlockPos();

        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) return;

        boolean activated = state.getValue(DyeableFizzlerEmitterBlock.ACTIVE);
        Direction facing = state.getValue(DyeableFizzlerEmitterBlock.FACING);
        Direction upDirection = ((DyeableFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);

        int distance = this.distanceToOtherSide(facing, upDirection);

        Boolean linkageDesired = LinkageIndicatorHelper.getLinkedDesiredActive(world, this);
        if (distance == 0) return;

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

        if (!activated) this.setActive(true, distance, facing, upDirection);
    }

    public void setActive(boolean active, int distance, Direction facing, Direction upDirection) {
        if (distance > 0) {
            setField(active, distance, facing, upDirection);

            BlockPos oppositeEmitterPos = this.getBlockPos().relative(facing, distance);
            BlockState oppositeEmitterState = this.level.getBlockState(oppositeEmitterPos);

            SoundEvent soundEvent = active ? SoundInit.FIZZLER_ACTIVATE.get() : SoundInit.FIZZLER_DEACTIVATE.get();
            float pitch = (ModUtil.randomSoundPitch() + 2) / 3;
            this.level.playSound(null, this.getBlockPos().relative(facing, distance / 2), soundEvent, SoundCategory.BLOCKS, 1, pitch);

            ((DyeableFizzlerEmitterBlock) oppositeEmitterState.getBlock()).setBlockStateValue(DyeableFizzlerEmitterBlock.ACTIVE, active, oppositeEmitterState, this.level, oppositeEmitterPos);
            ((DyeableFizzlerEmitterBlock) this.getBlockState().getBlock()).setBlockStateValue(DyeableFizzlerEmitterBlock.ACTIVE, active, this.getBlockState(), this.level, this.getBlockPos());

            ((DyeableFizzlerEmitterBlock) oppositeEmitterState.getBlock()).updateAllNeighbors(this.level, oppositeEmitterPos, oppositeEmitterState);
            ((DyeableFizzlerEmitterBlock) this.getBlockState().getBlock()).updateAllNeighbors(this.level, this.getBlockPos(), this.getBlockState());
            LinkedEmitterActiveMirror.mirror(this, active, distance, facing, upDirection);
        }
    }

    public void setField(boolean active, int distance, Direction facing, Direction upDirection) {
        DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) this.getBlockState().getBlock();
        boolean rotated = this.getBlockState().getValue(DyeableFizzlerEmitterBlock.ROTATED);

        for (int i = 1; i < distance; i++) {
            if (active) {
                BlockState fizzlerField = emitter.getFieldBlock().defaultBlockState()
                        .setValue(DyeableFizzlerFieldBlock.ROTATED, rotated)
                        .setValue(DyeableFizzlerFieldBlock.AXIS, facing.getAxis());
                this.level.setBlock(this.getBlockPos().relative(facing, i), fizzlerField, 2);
                this.level.setBlock(this.getBlockPos().relative(facing, i).relative(upDirection), fizzlerField.setValue(DyeableFizzlerFieldBlock.HALF, DoubleBlockHalf.UPPER), 2);
            } else {
                this.level.setBlock(this.getBlockPos().relative(facing, i), Blocks.AIR.defaultBlockState(), 2);
                this.level.setBlock(this.getBlockPos().relative(facing, i).relative(upDirection), Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }


    private int distanceToOtherSideFrom(BlockPos origin, BlockState originState, Direction direction, Direction upDirection) {
        if (!(originState.getBlock() instanceof DyeableFizzlerEmitterBlock)) return 0;

        DyeableFizzlerEmitterBlock originEmitter = (DyeableFizzlerEmitterBlock) originState.getBlock();
        for (int i = 1; i <= MAX_DISTANCE; i++) {
            BlockState lowerState = this.level.getBlockState(origin.relative(direction, i));
            BlockState upperState = this.level.getBlockState(origin.relative(direction, i).relative(upDirection));

            boolean lowerMatches = isOtherSideFor(originEmitter, lowerState, direction, false);
            boolean upperMatches = isOtherSideFor(originEmitter, upperState, direction, true);
            if (lowerMatches && upperMatches) return i;

            if (isBlockingField(lowerState, direction, false) || isBlockingField(upperState, direction, true)) return 0;
        }

        return 0;
    }

    private boolean isOtherSideFor(DyeableFizzlerEmitterBlock originEmitter, BlockState state,
                                   Direction direction, boolean upper) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) return false;

        DyeableFizzlerEmitterBlock otherEmitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        return otherEmitter.getColorName().equals(originEmitter.getColorName())
                && state.getValue(DyeableFizzlerEmitterBlock.FACING) == direction.getOpposite()
                && upper == (state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.UPPER);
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
        if (state.getBlock() instanceof DyeableFizzlerFieldBlock) {
            return state.getValue(DyeableFizzlerFieldBlock.AXIS) != direction.getAxis()
                    || upper != (state.getValue(DyeableFizzlerFieldBlock.HALF) == DoubleBlockHalf.UPPER);
        }

        return !state.getMaterial().isReplaceable();
    }

    public boolean isOtherSide(BlockState state, Direction direction, boolean upper) {
        BlockState current = this.getBlockState();
        if (!(current.getBlock() instanceof DyeableFizzlerEmitterBlock)) return false;

        if (state.getBlock() instanceof DyeableFizzlerEmitterBlock) {
            DyeableFizzlerEmitterBlock currentEmitter = (DyeableFizzlerEmitterBlock) current.getBlock();
            DyeableFizzlerEmitterBlock otherEmitter = (DyeableFizzlerEmitterBlock) state.getBlock();

            return otherEmitter.getColorName().equals(currentEmitter.getColorName())
                    && state.getValue(DyeableFizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && upper == (state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.UPPER);
        }

        return false;
    }

    @Override
    public List<BlockPos> getIndicatorPositions(BlockState state, World world, BlockPos pos) {
        Direction up = ((DyeableFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        Direction backwards = state.getValue(DyeableFizzlerEmitterBlock.FACING).getOpposite();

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
