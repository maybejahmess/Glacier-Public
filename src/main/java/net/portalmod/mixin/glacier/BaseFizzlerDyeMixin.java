package net.portalmod.mixin.glacier;

import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterTileEntity;
import net.portalmod.common.sorted.fizzler.FizzlerFieldBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Glacier addon hook: lets the original/base PortalMod fizzler emitter be dyed into a Glacier dyed fizzler. */
@Mixin(FizzlerEmitterBlock.class)
public abstract class BaseFizzlerDyeMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void glacier$convertBaseFizzlerWithDye(BlockState state, World world, BlockPos pos,
                                                   PlayerEntity player, Hand hand, BlockRayTraceResult hit,
                                                   CallbackInfoReturnable<ActionResultType> cir) {
        DyeColor dyeColor = DyedFizzlerUtil.getDyeColor(player.getItemInHand(hand));
        if (dyeColor == null) {
            return;
        }

        Block targetBlock = DyedFizzlerUtil.getEmitterBlock(dyeColor);
        if (!(targetBlock instanceof DyeableFizzlerEmitterBlock)) {
            return;
        }

        if (!world.isClientSide) {
            boolean converted = glacier$convertWholeBaseEmitterToDyed(state, world, pos, targetBlock);
            if (converted && !player.isCreative()) {
                player.getItemInHand(hand).shrink(1);
            }
        }

        cir.setReturnValue(ActionResultType.sidedSuccess(world.isClientSide));
    }

    private boolean glacier$convertWholeBaseEmitterToDyed(BlockState state, World world, BlockPos pos, Block targetBlock) {
        if (!(targetBlock instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        FizzlerEmitterBlock self = (FizzlerEmitterBlock) (Object) this;
        Direction upDirection = self.getUpperDirection(state);
        BlockPos otherHalfPos = state.getValue(FizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(upDirection)
                : pos.relative(upDirection.getOpposite());

        BlockState otherHalfState = world.getBlockState(otherHalfPos);
        if (!(otherHalfState.getBlock() instanceof FizzlerEmitterBlock)) {
            return false;
        }

        glacier$clearExistingBaseFizzlerField(state, world, pos);

        BlockState newClickedHalf = targetBlock.defaultBlockState()
                .setValue(DyeableFizzlerEmitterBlock.FACING, state.getValue(FizzlerEmitterBlock.FACING))
                .setValue(DyeableFizzlerEmitterBlock.ROTATED, state.getValue(FizzlerEmitterBlock.ROTATED))
                .setValue(DyeableFizzlerEmitterBlock.ACTIVE, false)
                .setValue(DyeableFizzlerEmitterBlock.HALF, state.getValue(FizzlerEmitterBlock.HALF));

        BlockState newOtherHalf = targetBlock.defaultBlockState()
                .setValue(DyeableFizzlerEmitterBlock.FACING, otherHalfState.getValue(FizzlerEmitterBlock.FACING))
                .setValue(DyeableFizzlerEmitterBlock.ROTATED, otherHalfState.getValue(FizzlerEmitterBlock.ROTATED))
                .setValue(DyeableFizzlerEmitterBlock.ACTIVE, false)
                .setValue(DyeableFizzlerEmitterBlock.HALF, otherHalfState.getValue(FizzlerEmitterBlock.HALF));

        // Convert both halves with neighbor reactions suppressed so the temporary mixed state does not break the emitter.
        world.setBlock(otherHalfPos, newOtherHalf, 18);
        world.setBlock(pos, newClickedHalf, 18);

        world.sendBlockUpdated(otherHalfPos, otherHalfState, newOtherHalf, 3);
        world.sendBlockUpdated(pos, state, newClickedHalf, 3);
        return true;
    }

    private void glacier$clearExistingBaseFizzlerField(BlockState state, World world, BlockPos pos) {
        FizzlerEmitterBlock self = (FizzlerEmitterBlock) (Object) this;
        Direction facing = state.getValue(FizzlerEmitterBlock.FACING);
        Direction upDirection = self.getUpperDirection(state);

        for (int i = 1; i <= FizzlerEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos lowerPos = pos.relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);

            BlockState lowerState = world.getBlockState(lowerPos);
            BlockState upperState = world.getBlockState(upperPos);

            if (lowerState.getBlock() instanceof FizzlerFieldBlock) {
                world.removeBlock(lowerPos, false);
            }

            if (upperState.getBlock() instanceof FizzlerFieldBlock) {
                world.removeBlock(upperPos, false);
            }

            if (lowerState.getBlock() instanceof FizzlerEmitterBlock) {
                BlockState inactive = lowerState.setValue(FizzlerEmitterBlock.ACTIVE, false);
                world.setBlock(lowerPos, inactive, 18);
                world.sendBlockUpdated(lowerPos, lowerState, inactive, 3);
                TileEntity te = world.getBlockEntity(lowerPos);
                if (te instanceof FizzlerEmitterTileEntity) {
                    ((FizzlerEmitterTileEntity) te).setActive(false, i, facing.getOpposite(), upDirection);
                }
                break;
            }

            if (!lowerState.getMaterial().isReplaceable()
                    && !(lowerState.getBlock() instanceof FizzlerFieldBlock)
                    && !(lowerState.getBlock() instanceof FizzlerEmitterBlock)) {
                break;
            }
        }
    }
}
