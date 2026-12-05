package net.portalmod.common.sorted.copycube;

import net.minecraft.block.BlockState;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzler.FizzlerFieldBlock;

public class CopyCubeResetFieldBlock extends FizzlerFieldBlock {
    public CopyCubeResetFieldBlock(Properties properties) {
        super(properties);
    }

    /** Counterpart to CopyCubeResetEmitterBlock#isValidConnection. */
    @Override
    public boolean isValidConnection(BlockState state, BlockState neighbor, Direction direction) {
        if (neighbor.getBlock() instanceof CopyCubeResetFieldBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof CopyCubeResetEmitterBlock) {
            return neighbor.getValue(FizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(FizzlerEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(FizzlerEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(FizzlerEmitterBlock.ACTIVE);
        }

        return false;
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!world.isClientSide && entity instanceof CopyCubeBase && this.isInsideField(entity.getBoundingBox(), pos, state)) {
            CopyCubeBase copy = (CopyCubeBase)entity;
            if (IcePickConfig.ignoresCopyReset(copy)) {
                if (!copy.isFizzling()) copy.onTouchingFizzler();
            } else {
                copy.resetCopiedState();
            }
        }
    }
}
