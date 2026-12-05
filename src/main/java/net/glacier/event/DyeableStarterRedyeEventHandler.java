package net.glacier.event;

import net.glacier.init.BlockInit;
import net.glacier.util.DyedFizzlerUtil;
import net.glacier.util.DyedLaserUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.Property;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;

public final class DyeableStarterRedyeEventHandler {
    private DyeableStarterRedyeEventHandler() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || player.level.isClientSide) {
            return;
        }

        Hand hand = event.getHand();
        ItemStack held = player.getItemInHand(hand);
        BlockPos pos = event.getPos();
        World world = player.level;
        BlockState oldState = world.getBlockState(pos);
        Block oldBlock = oldState.getBlock();

        if (held.getItem() == Items.WET_SPONGE) {
            if (handleWetSpongeReset(event, player, hand, held, world, pos, oldState, oldBlock)) {
                return;
            }
            return;
        }

        if (!(held.getItem() instanceof DyeItem)) {
            return;
        }

        DyeColor dye = ((DyeItem) held.getItem()).getDyeColor();

        if (oldBlock instanceof DyeableFizzlerEmitterBlock) {
            Block targetBlock = getFizzlerEmitterBlock(dye);
            if (!(targetBlock instanceof DyeableFizzlerEmitterBlock) || targetBlock == oldBlock) {
                return;
            }

            boolean converted = convertWholeDyeableFizzlerEmitter(oldState, world, pos, targetBlock);
            if (!converted) {
                return;
            }

            if (!player.isCreative()) {
                held.shrink(1);
            }

            event.setCancellationResult(ActionResultType.SUCCESS);
            event.setCanceled(true);
            return;
        }

        Block newBlock = getRedyedBlock(oldBlock, dye);
        if (newBlock == null || newBlock == oldBlock) {
            return;
        }

        BlockState newState = copySharedProperties(oldState, newBlock.defaultBlockState());
        world.setBlock(pos, newState, 3);

        if (!player.isCreative()) {
            held.shrink(1);
        }

        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }

    private static Block getRedyedBlock(Block block, DyeColor dye) {
        Block reflectiveGlass = getRedyedReflectiveGlassBlock(block, dye);
        if (reflectiveGlass != null) return reflectiveGlass;

        Block fizzler = getRedyedFizzlerBlock(block, dye);
        if (fizzler != null) return fizzler;

        return getRedyedLaserBlock(block, dye);
    }

    private static Block getRedyedReflectiveGlassBlock(Block block, DyeColor dye) {
        if (block == BlockInit.REFLECTIVE_GLASS.get()) {
            return getReflectiveGlassBlock(dye);
        }
        if (block == BlockInit.REFLECTIVE_GLASS_PANE.get()) {
            return getReflectiveGlassPaneBlock(dye);
        }

        DyeColor currentColor = DyedFizzlerUtil.getColorForReflectiveGlassBlock(block);
        if (currentColor == null) {
            return null;
        }
        boolean pane = block.getRegistryName() != null && block.getRegistryName().getPath().endsWith("_pane");
        return pane ? getReflectiveGlassPaneBlock(dye) : getReflectiveGlassBlock(dye);
    }

    private static Block getRedyedFizzlerBlock(Block block, DyeColor dye) {
        // White dyed fizzlers are two-block emitters with field/controller cleanup rules.
        return null;
    }

    private static Block getRedyedLaserBlock(Block block, DyeColor dye) {
        return getDyedLaserSameVariant(block, dye, false);
    }

    private static boolean handleWetSpongeReset(PlayerInteractEvent.RightClickBlock event, PlayerEntity player, Hand hand, ItemStack held,
                                                World world, BlockPos pos, BlockState oldState, Block oldBlock) {
        Block targetBlock = getSpongeResetBlock(oldBlock);
        if (targetBlock == null) {
            return false;
        }

        if (oldBlock instanceof DyeableFizzlerEmitterBlock) {
            boolean converted = convertWholeDyeableFizzlerEmitter(oldState, world, pos, targetBlock);
            if (!converted) {
                return false;
            }
        } else {
            BlockState newState = copySharedProperties(oldState, targetBlock.defaultBlockState());
            world.setBlock(pos, newState, 3);
        }

        replaceOneWetSpongeWithDrySponge(player, hand, held);
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
        return true;
    }

    private static Block getSpongeResetBlock(Block block) {
        Block reflectiveGlass = getSpongeResetReflectiveGlassBlock(block);
        if (reflectiveGlass != null) return reflectiveGlass;

        Block fizzler = getSpongeResetFizzlerBlock(block);
        if (fizzler != null) return fizzler;

        return getSpongeResetLaserBlock(block);
    }

    private static Block getSpongeResetReflectiveGlassBlock(Block block) {
        DyeColor color = DyedFizzlerUtil.getColorForReflectiveGlassBlock(block);
        if (color == null) return null;
        boolean pane = block.getRegistryName() != null && block.getRegistryName().getPath().endsWith("_pane");
        if (color == DyeColor.WHITE) {
            return pane ? BlockInit.REFLECTIVE_GLASS_PANE.get() : BlockInit.REFLECTIVE_GLASS.get();
        }
        return pane ? BlockInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get() : BlockInit.WHITE_STAINED_REFLECTIVE_GLASS.get();
    }

    private static Block getSpongeResetFizzlerBlock(Block block) {
        DyeColor color = DyedFizzlerUtil.getColorForBlock(block);
        if (color == null) return null;
        if (color == DyeColor.WHITE) {
            return net.portalmod.core.init.BlockInit.FIZZLER_EMITTER.get();
        }
        return BlockInit.WHITE_FIZZLER_EMITTER.get();
    }

    private static Block getSpongeResetLaserBlock(Block block) {
        DyeColor color = DyedLaserUtil.getColorForLaserBlock(block);
        if (color == null) return null;
        return getDyedLaserSameVariant(block, DyeColor.WHITE, color == DyeColor.WHITE);
    }

    private static Block getDyedLaserSameVariant(Block block, DyeColor dye, boolean whiteToBase) {
        if (block == BlockInit.LASER_EMITTER.get()) return BlockInit.DYED_LASER_EMITTERS.get(dye).get();
        if (block == BlockInit.LASER_EMITTER_LOWERED.get()) return BlockInit.DYED_LASER_EMITTERS_LOWERED.get(dye).get();
        if (block == BlockInit.LASER_CATCHER.get()) return BlockInit.DYED_LASER_CATCHERS.get(dye).get();
        if (block == BlockInit.LASER_CATCHER_LOWERED.get()) return BlockInit.DYED_LASER_CATCHERS_LOWERED.get(dye).get();
        if (block == BlockInit.LASER_RELAY.get()) return BlockInit.DYED_LASER_RELAYS.get(dye).get();
        if (block == BlockInit.WALL_LASER_EMITTER.get()) return BlockInit.DYED_WALL_LASER_EMITTERS.get(dye).get();
        if (block == BlockInit.WALL_LASER_EMITTER_LOWERED.get()) return BlockInit.DYED_WALL_LASER_EMITTERS_LOWERED.get(dye).get();
        if (block == BlockInit.WALL_LASER_CATCHER.get()) return BlockInit.DYED_WALL_LASER_CATCHERS.get(dye).get();
        if (block == BlockInit.WALL_LASER_CATCHER_LOWERED.get()) return BlockInit.DYED_WALL_LASER_CATCHERS_LOWERED.get(dye).get();

        if (!DyedLaserUtil.isDyedLaserBlock(block)) {
            return null;
        }

        if (DyedLaserUtil.isWallLoweredDyedLaserEmitterBlock(block)) {
            return whiteToBase ? BlockInit.WALL_LASER_EMITTER_LOWERED.get() : BlockInit.DYED_WALL_LASER_EMITTERS_LOWERED.get(dye).get();
        }
        if (DyedLaserUtil.isWallDyedLaserEmitterBlock(block)) {
            return whiteToBase ? BlockInit.WALL_LASER_EMITTER.get() : BlockInit.DYED_WALL_LASER_EMITTERS.get(dye).get();
        }
        if (DyedLaserUtil.isFullLoweredDyedLaserEmitterBlock(block)) {
            return whiteToBase ? BlockInit.LASER_EMITTER_LOWERED.get() : BlockInit.DYED_LASER_EMITTERS_LOWERED.get(dye).get();
        }
        if (DyedLaserUtil.isFullDyedLaserEmitterBlock(block)) {
            return whiteToBase ? BlockInit.LASER_EMITTER.get() : BlockInit.DYED_LASER_EMITTERS.get(dye).get();
        }
        if (DyedLaserUtil.isWallLoweredDyedLaserCatcherBlock(block)) {
            return whiteToBase ? BlockInit.WALL_LASER_CATCHER_LOWERED.get() : BlockInit.DYED_WALL_LASER_CATCHERS_LOWERED.get(dye).get();
        }
        if (DyedLaserUtil.isWallDyedLaserCatcherBlock(block)) {
            return whiteToBase ? BlockInit.WALL_LASER_CATCHER.get() : BlockInit.DYED_WALL_LASER_CATCHERS.get(dye).get();
        }
        if (DyedLaserUtil.isFullLoweredDyedLaserCatcherBlock(block)) {
            return whiteToBase ? BlockInit.LASER_CATCHER_LOWERED.get() : BlockInit.DYED_LASER_CATCHERS_LOWERED.get(dye).get();
        }
        if (DyedLaserUtil.isDyedLaserCatcherBlock(block)) {
            return whiteToBase ? BlockInit.LASER_CATCHER.get() : BlockInit.DYED_LASER_CATCHERS.get(dye).get();
        }
        if (DyedLaserUtil.isDyedLaserRelayBlock(block)) {
            return whiteToBase ? BlockInit.LASER_RELAY.get() : BlockInit.DYED_LASER_RELAYS.get(dye).get();
        }

        return null;
    }

    private static Block getReflectiveGlassBlock(DyeColor color) {
        switch (color) {
            case WHITE: return BlockInit.WHITE_STAINED_REFLECTIVE_GLASS.get();
            case ORANGE: return BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS.get();
            case MAGENTA: return BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get();
            case LIGHT_BLUE: return BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get();
            case YELLOW: return BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS.get();
            case LIME: return BlockInit.LIME_STAINED_REFLECTIVE_GLASS.get();
            case PINK: return BlockInit.PINK_STAINED_REFLECTIVE_GLASS.get();
            case GRAY: return BlockInit.GRAY_STAINED_REFLECTIVE_GLASS.get();
            case LIGHT_GRAY: return BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get();
            case CYAN: return BlockInit.CYAN_STAINED_REFLECTIVE_GLASS.get();
            case PURPLE: return BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS.get();
            case BLUE: return BlockInit.BLUE_STAINED_REFLECTIVE_GLASS.get();
            case BROWN: return BlockInit.BROWN_STAINED_REFLECTIVE_GLASS.get();
            case GREEN: return BlockInit.GREEN_STAINED_REFLECTIVE_GLASS.get();
            case RED: return BlockInit.RED_STAINED_REFLECTIVE_GLASS.get();
            case BLACK: return BlockInit.BLACK_STAINED_REFLECTIVE_GLASS.get();
            default: return null;
        }
    }

    private static Block getReflectiveGlassPaneBlock(DyeColor color) {
        switch (color) {
            case WHITE: return BlockInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get();
            case ORANGE: return BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get();
            case MAGENTA: return BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get();
            case LIGHT_BLUE: return BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get();
            case YELLOW: return BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get();
            case LIME: return BlockInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get();
            case PINK: return BlockInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get();
            case GRAY: return BlockInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get();
            case LIGHT_GRAY: return BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get();
            case CYAN: return BlockInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get();
            case PURPLE: return BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get();
            case BLUE: return BlockInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get();
            case BROWN: return BlockInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get();
            case GREEN: return BlockInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get();
            case RED: return BlockInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get();
            case BLACK: return BlockInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get();
            default: return null;
        }
    }

    private static Block getFizzlerEmitterBlock(DyeColor color) {
        switch (color) {
            case WHITE: return BlockInit.WHITE_FIZZLER_EMITTER.get();
            case ORANGE: return BlockInit.ORANGE_FIZZLER_EMITTER.get();
            case MAGENTA: return BlockInit.MAGENTA_FIZZLER_EMITTER.get();
            case LIGHT_BLUE: return BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get();
            case YELLOW: return BlockInit.YELLOW_FIZZLER_EMITTER.get();
            case LIME: return BlockInit.LIME_FIZZLER_EMITTER.get();
            case PINK: return BlockInit.PINK_FIZZLER_EMITTER.get();
            case GRAY: return BlockInit.GRAY_FIZZLER_EMITTER.get();
            case LIGHT_GRAY: return BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get();
            case CYAN: return BlockInit.CYAN_FIZZLER_EMITTER.get();
            case PURPLE: return BlockInit.PURPLE_FIZZLER_EMITTER.get();
            case BLUE: return BlockInit.BLUE_FIZZLER_EMITTER.get();
            case BROWN: return BlockInit.BROWN_FIZZLER_EMITTER.get();
            case GREEN: return BlockInit.GREEN_FIZZLER_EMITTER.get();
            case RED: return BlockInit.RED_FIZZLER_EMITTER.get();
            case BLACK: return BlockInit.BLACK_FIZZLER_EMITTER.get();
            default: return null;
        }
    }

    private static boolean convertWholeWhiteFizzlerEmitterToDyed(BlockState state, World world, BlockPos pos, Block targetBlock) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)
                || !(targetBlock instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        DyeableFizzlerEmitterBlock sourceEmitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        Direction upDirection = sourceEmitter.getUpperDirection(state);
        BlockPos otherHalfPos = state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(upDirection)
                : pos.relative(upDirection.getOpposite());

        BlockState otherHalfState = world.getBlockState(otherHalfPos);
        if (otherHalfState.getBlock() != BlockInit.WHITE_FIZZLER_EMITTER.get()) {
            return false;
        }

        clearExistingWhiteFizzlerField(state, world, pos);

        BlockState newClickedHalf = targetBlock.defaultBlockState()
                .setValue(DyeableFizzlerEmitterBlock.FACING, state.getValue(DyeableFizzlerEmitterBlock.FACING))
                .setValue(DyeableFizzlerEmitterBlock.ROTATED, state.getValue(DyeableFizzlerEmitterBlock.ROTATED))
                .setValue(DyeableFizzlerEmitterBlock.ACTIVE, false)
                .setValue(DyeableFizzlerEmitterBlock.HALF, state.getValue(DyeableFizzlerEmitterBlock.HALF));

        BlockState newOtherHalf = targetBlock.defaultBlockState()
                .setValue(DyeableFizzlerEmitterBlock.FACING, otherHalfState.getValue(DyeableFizzlerEmitterBlock.FACING))
                .setValue(DyeableFizzlerEmitterBlock.ROTATED, otherHalfState.getValue(DyeableFizzlerEmitterBlock.ROTATED))
                .setValue(DyeableFizzlerEmitterBlock.ACTIVE, false)
                .setValue(DyeableFizzlerEmitterBlock.HALF, otherHalfState.getValue(DyeableFizzlerEmitterBlock.HALF));

        world.setBlock(otherHalfPos, newOtherHalf, 18);
        world.setBlock(pos, newClickedHalf, 18);

        world.sendBlockUpdated(otherHalfPos, otherHalfState, newOtherHalf, 3);
        world.sendBlockUpdated(pos, state, newClickedHalf, 3);
        updateEmitterPairNeighbors(world, pos, otherHalfPos, newClickedHalf.getBlock());
        return true;
    }

    private static boolean convertWholeDyeableFizzlerEmitter(BlockState state, World world, BlockPos pos, Block targetBlock) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        DyeableFizzlerEmitterBlock sourceEmitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        Direction upDirection = sourceEmitter.getUpperDirection(state);
        BlockPos otherHalfPos = state.getValue(DyeableFizzlerEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(upDirection)
                : pos.relative(upDirection.getOpposite());

        BlockState otherHalfState = world.getBlockState(otherHalfPos);
        if (!(otherHalfState.getBlock() instanceof DyeableFizzlerEmitterBlock)) {
            return false;
        }

        clearExistingWhiteFizzlerField(state, world, pos);

        BlockState newClickedHalf = copySharedProperties(state, targetBlock.defaultBlockState())
                .setValue(DyeableFizzlerEmitterBlock.HALF, state.getValue(DyeableFizzlerEmitterBlock.HALF));
        newClickedHalf = setBooleanPropertyByName(newClickedHalf, "active", false);
        BlockState newOtherHalf = copySharedProperties(otherHalfState, targetBlock.defaultBlockState())
                .setValue(DyeableFizzlerEmitterBlock.HALF, otherHalfState.getValue(DyeableFizzlerEmitterBlock.HALF));
        newOtherHalf = setBooleanPropertyByName(newOtherHalf, "active", false);

        world.setBlock(otherHalfPos, newOtherHalf, 18);
        world.setBlock(pos, newClickedHalf, 18);
        world.sendBlockUpdated(otherHalfPos, otherHalfState, newOtherHalf, 3);
        world.sendBlockUpdated(pos, state, newClickedHalf, 3);
        updateEmitterPairNeighbors(world, pos, otherHalfPos, newClickedHalf.getBlock());
        return true;
    }

    private static void clearExistingWhiteFizzlerField(BlockState state, World world, BlockPos pos) {
        DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) state.getBlock();
        Direction facing = state.getValue(DyeableFizzlerEmitterBlock.FACING);
        Direction upDirection = emitter.getUpperDirection(state);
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
                deactivateDyedFizzlerHalf(world, lowerPos, lowerState);
                deactivateDyedFizzlerHalf(world, upperPos, upperState);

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

    private static void deactivateDyedFizzlerHalf(World world, BlockPos pos, BlockState state) {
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

    private static BlockState setBooleanPropertyByName(BlockState state, String name, boolean value) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals(name) && property.getValueClass() == Boolean.class) {
                return setBooleanProperty(state, property, value);
            }
        }
        return state;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState setBooleanProperty(BlockState state, Property<?> property, boolean value) {
        return state.setValue((Property) property, value);
    }

    private static BlockState copySharedProperties(BlockState oldState, BlockState newState) {
        for (Property<?> oldProperty : oldState.getProperties()) {
            Property<?> targetProperty = findMatchingProperty(newState, oldProperty);
            if (targetProperty != null) {
                newState = copyProperty(oldState, newState, oldProperty, targetProperty);
            }
        }
        return newState;
    }

    private static Property<?> findMatchingProperty(BlockState state, Property<?> oldProperty) {
        if (state.hasProperty(oldProperty)) {
            return oldProperty;
        }
        for (Property<?> candidate : state.getProperties()) {
            if (candidate.getName().equals(oldProperty.getName())
                    && candidate.getValueClass() == oldProperty.getValueClass()) {
                return candidate;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState copyProperty(BlockState oldState, BlockState newState, Property<?> oldProperty, Property<?> targetProperty) {
        return newState.setValue((Property) targetProperty, (Comparable) oldState.getValue(oldProperty));
    }
}
