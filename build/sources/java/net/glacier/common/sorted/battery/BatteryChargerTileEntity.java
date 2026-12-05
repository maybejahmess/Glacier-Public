package net.glacier.common.sorted.battery;

import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.BlockState;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.cube.glacier.BatteryCubeBase;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Battery Charger controller. */
public class BatteryChargerTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    private static final int CHARGE_TICKS_PER_TICK = 8;

    public BatteryChargerTileEntity() {
        super(TileEntityTypeInit.BATTERY_CHARGER.get());
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BatteryChargerBlock)) {
            return;
        }

        if (this.level.getGameTime() % 4L == 0L) {
            state = this.applyIndicatorPower(state);
        }

        List<BatteryCubeBase> containedCubes = this.getContainedBatteryCubes(state);
        List<CopyCubeBase> containedCopiedBatteryCubes = this.getContainedCopiedBatteryCubes(state);

        if (state.hasProperty(BatteryChargerBlock.POWERED) && state.getValue(BatteryChargerBlock.POWERED)) {
            for (BatteryCubeBase cube : containedCubes) {
                cube.rechargeBatteryTicks(CHARGE_TICKS_PER_TICK);
            }
            for (CopyCubeBase copyCube : containedCopiedBatteryCubes) {
                copyCube.rechargeCopiedBatteryTicks(CHARGE_TICKS_PER_TICK);
            }
        }

        /* Update the charger's front light after recharge is applied, not before. */
        this.updateDisplayedChargeStage(state, containedCubes, containedCopiedBatteryCubes);
    }

    private List<BatteryCubeBase> getContainedBatteryCubes(BlockState state) {
        if (this.level == null) {
            return java.util.Collections.emptyList();
        }

        AxisAlignedBB chargeBox = BatteryChargerBlock.getChargeBox(this.worldPosition, state);
        return this.level.getEntitiesOfClass(BatteryCubeBase.class, chargeBox,
                cube -> cube != null && cube.isAlive() && !cube.isFizzling());
    }

    private List<CopyCubeBase> getContainedCopiedBatteryCubes(BlockState state) {
        if (this.level == null) {
            return java.util.Collections.emptyList();
        }

        AxisAlignedBB chargeBox = BatteryChargerBlock.getChargeBox(this.worldPosition, state);
        return this.level.getEntitiesOfClass(CopyCubeBase.class, chargeBox,
                copyCube -> copyCube != null
                        && copyCube.isAlive()
                        && !copyCube.isFizzling()
                        && copyCube.isCopiedBatteryCubeProfile());
    }

    private BlockState updateDisplayedChargeStage(BlockState state, List<BatteryCubeBase> containedCubes,
                                                  List<CopyCubeBase> containedCopiedBatteryCubes) {
        World world = this.level;
        if (world == null || !state.hasProperty(BatteryChargerBlock.CHARGE_STAGE)) {
            return state;
        }

        int stage = 0;
        for (BatteryCubeBase cube : containedCubes) {
            stage = Math.max(stage, getChargerLightStage(cube));
        }
        for (CopyCubeBase copyCube : containedCopiedBatteryCubes) {
            stage = Math.max(stage, getChargerLightStage(copyCube));
        }

        if (state.getValue(BatteryChargerBlock.CHARGE_STAGE) != stage) {
            BlockState updated = state.setValue(BatteryChargerBlock.CHARGE_STAGE, stage);
            world.setBlock(this.worldPosition, updated, 3);
            return updated;
        }

        return state;
    }

    private static int getChargerLightStage(BatteryCubeBase cube) {
        return cube == null ? 0 : cube.getBillboardChargeStage();
    }

    private static int getChargerLightStage(CopyCubeBase copyCube) {
        return copyCube == null ? 0 : copyCube.getCopiedBatteryBillboardChargeStage();
    }

    private BlockState applyIndicatorPower(BlockState state) {
        World world = this.level;
        if (world == null || !(state.getBlock() instanceof BatteryChargerBlock)
                || !state.hasProperty(BatteryChargerBlock.POWERED)) {
            return state;
        }

        IndicatorInfo indicatorInfo = this.checkIndicators(state, world, this.worldPosition);
        if (!indicatorInfo.hasIndicators) {
            /* An Indicator whose Battery Chargers output is disabled is absent. */
            BatteryChargerBlock block = (BatteryChargerBlock) state.getBlock();
            block.updateAntlineActivation(state, world, this.worldPosition);
            return world.getBlockState(this.worldPosition);
        }

        boolean shouldCharge = indicatorInfo.allIndicatorsActivated;
        if (state.getValue(BatteryChargerBlock.POWERED) != shouldCharge) {
            BlockState updated = state.setValue(BatteryChargerBlock.POWERED, shouldCharge);
            world.setBlock(this.worldPosition, updated, 3);
            return updated;
        }

        return state;
    }

    @Override
    public List<BlockPos> getIndicatorPositions(BlockState blockState, World world, BlockPos pos) {
        List<BlockPos> positions = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();

        if (!(blockState.getBlock() instanceof BatteryChargerBlock)) {
            return positions;
        }

        Direction facing = blockState.getValue(BatteryChargerBlock.FACING);

        /* Match the full-block laser emitter check zones: directly around the block, around the open/front bay hub, around the rear/mounted wiring hub. */
        addIndicatorPositionsAround(positions, seen, pos, null);
        addIndicatorPositionsAround(positions, seen, pos.relative(facing), pos);
        addIndicatorPositionsAround(positions, seen, pos.relative(facing.getOpposite()), pos);

        return positions;
    }

    private static void addIndicatorPositionsAround(List<BlockPos> positions, Set<BlockPos> seen,
                                                    BlockPos center, BlockPos excluded) {
        for (Direction direction : Direction.values()) {
            BlockPos indicatorPos = center.relative(direction);
            if (indicatorPos.equals(excluded) || !seen.add(indicatorPos)) {
                continue;
            }
            positions.add(indicatorPos.immutable());
        }
    }
}
