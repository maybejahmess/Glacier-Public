package net.glacier.event;

import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterTileEntity;
import net.portalmod.common.sorted.fizzler.FizzlerFieldBlock;

@Mod.EventBusSubscriber(modid = "glacier", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BaseFizzlerDyeEventHandler {
    private BaseFizzlerDyeEventHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBaseFizzler(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        BlockState state = world.getBlockState(pos);
        PlayerEntity player = event.getPlayer();
        Hand hand = event.getHand();
        ItemStack heldStack = player.getItemInHand(hand);

        if (state.getBlock() instanceof DyeableFizzlerEmitterBlock) {
            if (heldStack.getItem() == Items.WET_SPONGE) {
                if (!world.isClientSide) {
                    boolean converted = convertWholeDyedEmitterToBase(state, world, pos);
                    if (converted) {
                        replaceOneWetSpongeWithDrySponge(player, hand, heldStack);
                    }
                }

                event.setCancellationResult(ActionResultType.sidedSuccess(world.isClientSide));
                event.setCanceled(true);
            }
            return;
        }

        if (!(state.getBlock() instanceof FizzlerEmitterBlock)) {
            return;
        }

        DyeColor dyeColor = DyedFizzlerUtil.getDyeColor(heldStack);
        if (dyeColor == null) {
            return;
        }

        Block targetBlock = DyedFizzlerUtil.getEmitterBlock(dyeColor);
        if (!(targetBlock instanceof DyeableFizzlerEmitterBlock)) {
            return;
        }

        if (!world.isClientSide) {
            boolean converted = convertWholeBaseEmitterToDyed(state, world, pos, targetBlock);
            if (converted && !player.isCreative()) {
                heldStack.shrink(1);
            }
        }

        event.setCancellationResult(ActionResultType.sidedSuccess(world.isClientSide));
        event.setCanceled(true);
    }

    private static boolean convertWholeBaseEmitterToDyed(BlockState state, World world, BlockPos pos, Block targetBlock) {
        if (!(targetBlock instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        FizzlerEmitterBlock baseEmitter = (FizzlerEmitterBlock) state.getBlock();
        Direction upDirection = baseEmitter.getUpperDirection(state);
        BlockPos otherHalfPos = state.getValue(FizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(upDirection)
                : pos.relative(upDirection.getOpposite());

        BlockState otherHalfState = world.getBlockState(otherHalfPos);
        if (!(otherHalfState.getBlock() instanceof FizzlerEmitterBlock)) {
            return false;
        }

        // Only convert matching normal PortalMod fizzler halves.
        if (otherHalfState.getBlock() instanceof DyeableFizzlerEmitterBlock) {
            return false;
        }

        clearExistingBaseFizzlerField(state, world, pos);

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

        // Convert paired half first and suppress neighbor reactions until both halves are dyed.
        world.setBlock(otherHalfPos, newOtherHalf, 18);
        world.setBlock(pos, newClickedHalf, 18);

        world.sendBlockUpdated(otherHalfPos, otherHalfState, newOtherHalf, 3);
        world.sendBlockUpdated(pos, state, newClickedHalf, 3);
        updateEmitterPairNeighbors(world, pos, otherHalfPos, newClickedHalf.getBlock());
        return true;
    }

    private static boolean convertWholeDyedEmitterToBase(BlockState state, World world, BlockPos pos) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        DyeableFizzlerEmitterBlock dyedEmitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        Direction upDirection = dyedEmitter.getUpperDirection(state);
        BlockPos otherHalfPos = state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(upDirection)
                : pos.relative(upDirection.getOpposite());

        BlockState otherHalfState = world.getBlockState(otherHalfPos);
        if (!(otherHalfState.getBlock() instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        // Critical fix: remove the existing colored field and deactivate the opposite colored emitter before one end is converted back to the.
        clearExistingDyedFizzlerField(state, world, pos);

        Block baseBlock = net.portalmod.core.init.BlockInit.FIZZLER_EMITTER.get();

        BlockState newClickedHalf = baseBlock.defaultBlockState()
                .setValue(FizzlerEmitterBlock.FACING, state.getValue(DyeableFizzlerEmitterBlock.FACING))
                .setValue(FizzlerEmitterBlock.ROTATED, state.getValue(DyeableFizzlerEmitterBlock.ROTATED))
                .setValue(FizzlerEmitterBlock.ACTIVE, false)
                .setValue(FizzlerEmitterBlock.HALF, state.getValue(DyeableFizzlerEmitterBlock.HALF));

        BlockState newOtherHalf = baseBlock.defaultBlockState()
                .setValue(FizzlerEmitterBlock.FACING, otherHalfState.getValue(DyeableFizzlerEmitterBlock.FACING))
                .setValue(FizzlerEmitterBlock.ROTATED, otherHalfState.getValue(DyeableFizzlerEmitterBlock.ROTATED))
                .setValue(FizzlerEmitterBlock.ACTIVE, false)
                .setValue(FizzlerEmitterBlock.HALF, otherHalfState.getValue(DyeableFizzlerEmitterBlock.HALF));

        world.setBlock(otherHalfPos, newOtherHalf, 18);
        world.setBlock(pos, newClickedHalf, 18);

        world.sendBlockUpdated(otherHalfPos, otherHalfState, newOtherHalf, 3);
        world.sendBlockUpdated(pos, state, newClickedHalf, 3);
        updateEmitterPairNeighbors(world, pos, otherHalfPos, newClickedHalf.getBlock());
        return true;
    }

    private static void replaceOneWetSpongeWithDrySponge(PlayerEntity player, Hand hand, ItemStack stack) {
        if (player.isCreative()) {
            return;
        }

        ItemStack drySponge = new ItemStack(Items.SPONGE);
        if (stack.getCount() <= 1) {
            player.setItemInHand(hand, drySponge);
            return;
        }

        stack.shrink(1);
        player.drop(drySponge, false);
    }

    private static void clearExistingBaseFizzlerField(BlockState state, World world, BlockPos pos) {
        FizzlerEmitterBlock baseEmitter = (FizzlerEmitterBlock) state.getBlock();
        Direction facing = state.getValue(FizzlerEmitterBlock.FACING);
        Direction upDirection = baseEmitter.getUpperDirection(state);
        BlockPos lowerEmitterPos = state.getValue(FizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos
                : pos.relative(upDirection.getOpposite());

        for (int i = 1; i <= FizzlerEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos lowerPos = lowerEmitterPos.relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);

            BlockState lowerState = world.getBlockState(lowerPos);
            BlockState upperState = world.getBlockState(upperPos);

            if (lowerState.getBlock() instanceof FizzlerFieldBlock) {
                world.setBlockAndUpdate(lowerPos, Blocks.AIR.defaultBlockState());
            }

            if (upperState.getBlock() instanceof FizzlerFieldBlock) {
                world.setBlockAndUpdate(upperPos, Blocks.AIR.defaultBlockState());
            }

            if (lowerState.getBlock() instanceof FizzlerEmitterBlock) {
                deactivateBaseEmitterHalf(world, lowerPos, lowerState);
                deactivateBaseEmitterHalf(world, upperPos, upperState);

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

    private static void clearExistingDyedFizzlerField(BlockState state, World world, BlockPos pos) {
        DyeableFizzlerEmitterBlock dyedEmitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        Direction facing = state.getValue(DyeableFizzlerEmitterBlock.FACING);
        Direction upDirection = dyedEmitter.getUpperDirection(state);
        BlockPos lowerEmitterPos = state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos
                : pos.relative(upDirection.getOpposite());

        for (int i = 1; i <= DyeableFizzlerEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos lowerPos = lowerEmitterPos.relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);

            BlockState lowerState = world.getBlockState(lowerPos);
            BlockState upperState = world.getBlockState(upperPos);

            if (lowerState.getBlock() instanceof DyeableFizzlerFieldBlock) {
                world.setBlockAndUpdate(lowerPos, Blocks.AIR.defaultBlockState());
            }

            if (upperState.getBlock() instanceof DyeableFizzlerFieldBlock) {
                world.setBlockAndUpdate(upperPos, Blocks.AIR.defaultBlockState());
            }

            if (lowerState.getBlock() instanceof DyeableFizzlerEmitterBlock) {
                deactivateDyedEmitterHalf(world, lowerPos, lowerState);
                deactivateDyedEmitterHalf(world, upperPos, upperState);

                TileEntity te = world.getBlockEntity(lowerPos);
                if (te instanceof DyeableFizzlerEmitterTileEntity) {
                    ((DyeableFizzlerEmitterTileEntity) te).setActive(false, i, facing.getOpposite(), upDirection);
                }
                break;
            }

            if (!lowerState.getMaterial().isReplaceable()
                    && !(lowerState.getBlock() instanceof DyeableFizzlerFieldBlock)
                    && !(lowerState.getBlock() instanceof DyeableFizzlerEmitterBlock)) {
                break;
            }
        }
    }

    private static void deactivateBaseEmitterHalf(World world, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof FizzlerEmitterBlock)) {
            return;
        }

        BlockState inactive = state.setValue(FizzlerEmitterBlock.ACTIVE, false);
        world.setBlock(pos, inactive, 18);
        world.sendBlockUpdated(pos, state, inactive, 3);
        world.updateNeighborsAt(pos, inactive.getBlock());
    }

    private static void deactivateDyedEmitterHalf(World world, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) {
            return;
        }

        BlockState inactive = state.setValue(DyeableFizzlerEmitterBlock.ACTIVE, false);
        world.setBlock(pos, inactive, 18);
        world.sendBlockUpdated(pos, state, inactive, 3);
        world.updateNeighborsAt(pos, inactive.getBlock());
    }

    private static void updateEmitterPairNeighbors(World world, BlockPos firstPos, BlockPos secondPos, Block changedBlock) {
        world.updateNeighborsAt(firstPos, changedBlock);
        world.updateNeighborsAt(secondPos, changedBlock);

        for (Direction direction : Direction.values()) {
            world.updateNeighborsAt(firstPos.relative(direction), changedBlock);
            world.updateNeighborsAt(secondPos.relative(direction), changedBlock);
        }
    }
}
