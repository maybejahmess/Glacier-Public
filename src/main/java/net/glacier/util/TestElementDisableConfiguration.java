package net.glacier.util;

import net.glacier.Glacier;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.state.BooleanProperty;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;
import net.portalmod.common.blocks.MultiBlock;
import net.portalmod.common.sorted.antline.AntlineActivated;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import net.portalmod.common.sorted.antline.indicator.AntlineDecoderBlock;
import net.portalmod.common.sorted.antline.indicator.AntlineDevice;
import net.portalmod.common.sorted.antline.indicator.AntlineEncoderBlock;
import net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock;
import net.portalmod.common.sorted.antline.indicator.AntlineOutput;
import net.portalmod.common.sorted.antline.indicator.AntlineTimerBlock;
import net.portalmod.common.sorted.button.StandingButtonBlock;
import net.portalmod.common.sorted.button.SuperButtonBlock;
import net.portalmod.common.sorted.cubedropper.CubeDropperBlock;
import net.portalmod.common.sorted.door.ChamberDoorBlock;
import net.portalmod.common.sorted.faithplate.FaithPlateBlock;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Ice Pick power-disable state for PortalMod test elements. */
public final class TestElementDisableConfiguration {
    public static final BooleanProperty DISABLED = BooleanProperty.create("disabled");
    public static final BooleanProperty VISUALLY_DISABLED = BooleanProperty.create("visually_disabled");

    public static final String TARGET_TEST_ELEMENT_NBT = "GlacierTargetTestElementDisable";
    public static final String TARGET_POS_NBT = "GlacierTestElementPos";
    public static final String DISABLED_NBT = "GlacierElementDisabled";
    public static final String VISUALLY_DISABLED_NBT = "GlacierElementVisuallyDisabled";
    public static final String DISPLAY_NAME_NBT = "GlacierTestElementName";

    private static final String DATA_NAME = Glacier.MODID + "_test_element_disable";

    private TestElementDisableConfiguration() {
    }

    /** Keep this list limited to the elements with supplied disabled visuals. */
    public static boolean supportsBlock(Block block) {
        if (block == null) return false;
        Class<?> type = block.getClass();
        String name = type.getName();
        return block instanceof SuperButtonBlock
                || block instanceof StandingButtonBlock
                || block instanceof CubeDropperBlock
                || block instanceof AntlineBlock
                || block instanceof FaithPlateBlock
                || block instanceof ChamberDoorBlock
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineEncoderBlock")
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineDecoderBlock")
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock")
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineTimerBlock");
    }

    /** Used during state-container construction before registry names exist. */
    public static boolean shouldHaveDisabledProperty(Block block) {
        return supportsBlock(block);
    }

    public static boolean supports(BlockState state) {
        return state != null && supportsBlock(state.getBlock());
    }

    /** Backward-compatible name used by behavior mixins: Disabled now means functionally disabled only. */
    public static boolean isDisabled(BlockState state) {
        return isFunctionallyDisabled(state);
    }

    public static boolean isFunctionallyDisabled(BlockState state) {
        return supports(state) && state.hasProperty(DISABLED) && state.getValue(DISABLED);
    }

    public static boolean isVisuallyDisabled(BlockState state) {
        return supports(state) && state.hasProperty(VISUALLY_DISABLED) && state.getValue(VISUALLY_DISABLED);
    }

    public static boolean isAntlineOrIndicator(BlockState state) {
        if (state == null) return false;
        Block block = state.getBlock();
        if (block instanceof AntlineBlock) return true;
        String name = block.getClass().getName();
        return name.equals("net.portalmod.common.sorted.antline.indicator.AntlineEncoderBlock")
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineDecoderBlock")
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock")
                || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineTimerBlock");
    }

    @Nullable
    public static CompoundNBT snapshot(World world, BlockPos clickedPos) {
        if (world == null || clickedPos == null || !supports(world.getBlockState(clickedPos))) return null;
        BlockPos mainPos = canonicalPos(world, clickedPos);
        if (mainPos == null) return null;

        CompoundNBT data = new CompoundNBT();
        data.putBoolean(TARGET_TEST_ELEMENT_NBT, true);
        data.putLong(TARGET_POS_NBT, mainPos.asLong());
        data.putBoolean(DISABLED_NBT, manualFunctionallyDisabled(world, mainPos));
        data.putBoolean(VISUALLY_DISABLED_NBT, manualVisuallyDisabled(world, mainPos));
        data.putString(DISPLAY_NAME_NBT, displayName(world.getBlockState(mainPos)));
        return data;
    }

    /** Adds the placed-element Disabled state to a compound configuration payload (notably Cube Droppers). */
    public static void mergeSnapshot(CompoundNBT destination, World world, BlockPos pos) {
        if (destination == null) return;
        CompoundNBT generic = snapshot(world, pos);
        if (generic == null) return;
        destination.putBoolean(TARGET_TEST_ELEMENT_NBT, true);
        destination.putLong(TARGET_POS_NBT, generic.getLong(TARGET_POS_NBT));
        destination.putBoolean(DISABLED_NBT, generic.getBoolean(DISABLED_NBT));
        destination.putBoolean(VISUALLY_DISABLED_NBT, generic.getBoolean(VISUALLY_DISABLED_NBT));
        destination.putString(DISPLAY_NAME_NBT, generic.getString(DISPLAY_NAME_NBT));
    }

    public static boolean apply(World world, CompoundNBT data) {
        if (!(world instanceof ServerWorld) || data == null || !data.getBoolean(TARGET_TEST_ELEMENT_NBT)) return false;
        BlockPos requested = BlockPos.of(data.getLong(TARGET_POS_NBT));
        if (!supports(world.getBlockState(requested))) return false;
        BlockPos mainPos = canonicalPos(world, requested);
        if (mainPos == null) return false;

        Data saved = data((ServerWorld)world);
        boolean functional = data.getBoolean(DISABLED_NBT);
        boolean visual = data.contains(VISUALLY_DISABLED_NBT, 1)
                ? data.getBoolean(VISUALLY_DISABLED_NBT) : functional;
        saved.setFunctional(mainPos, functional);
        saved.setVisual(mainPos, visual);
        refreshEffectiveState((ServerWorld)world, mainPos);
        return true;
    }

    /** Clears saved ownership when a supported element is actually removed. */
    public static void onRemoved(ServerWorld world, BlockPos pos, BlockState oldState) {
        if (world == null || pos == null || !supports(oldState)) return;
        BlockPos mainPos = canonicalPosFromState(oldState, pos);
        data(world).remove(mainPos);
    }

    public static boolean manualDisabled(World world, BlockPos pos) {
        return manualFunctionallyDisabled(world, pos);
    }

    public static boolean manualFunctionallyDisabled(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld) || pos == null) {
            return world != null && pos != null && isFunctionallyDisabled(world.getBlockState(pos));
        }
        return data((ServerWorld)world).isFunctional(canonicalPos(world, pos));
    }

    public static boolean manualVisuallyDisabled(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld) || pos == null) {
            return world != null && pos != null && isVisuallyDisabled(world.getBlockState(pos));
        }
        return data((ServerWorld)world).isVisual(canonicalPos(world, pos));
    }

    /** A freshly placed element must not inherit a previous block's Ice Pick profile merely because it occupies the same coordinates. */
    public static void onPlaced(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null || !supports(world.getBlockState(pos))) return;
        BlockPos mainPos = canonicalPos(world, pos);
        if (mainPos == null) return;
        data(world).remove(mainPos);
        refreshEffectiveState(world, mainPos);
    }

    /** Re-evaluates one supported element against its saved manual Disabled state. */
    public static void refresh(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld) || pos == null || !supports(world.getBlockState(pos))) return;
        refreshEffectiveState((ServerWorld)world, canonicalPos(world, pos));
    }

    @Nullable
    public static BlockPos canonicalPos(World world, BlockPos pos) {
        if (world == null || pos == null) return null;
        return canonicalPosFromState(world.getBlockState(pos), pos);
    }

    @Nullable
    private static BlockPos canonicalPosFromState(BlockState state, BlockPos pos) {
        if (state == null || pos == null || !supports(state)) return null;
        Block block = state.getBlock();
        if (block instanceof MultiBlock) {
            return ((MultiBlock)block).getMainPosition(state, pos);
        }
        return pos.immutable();
    }

    public static List<BlockPos> allParts(World world, BlockPos mainPos) {
        if (world == null || mainPos == null) return new ArrayList<>();
        BlockState mainState = world.getBlockState(mainPos);
        return allPartsFromState(world, mainState, mainPos);
    }

    private static List<BlockPos> allPartsFromState(World world, BlockState state, BlockPos pos) {
        List<BlockPos> result = new ArrayList<>();
        if (state == null || !supports(state)) return result;
        Block block = state.getBlock();
        if (block instanceof MultiBlock) {
            BlockPos main = ((MultiBlock)block).getMainPosition(state, pos);
            BlockState mainState = world.getBlockState(main);
            if (!mainState.is(block)) mainState = state;
            result.addAll(((MultiBlock)block).getAllPositions(mainState, main));
        } else {
            result.add(pos.immutable());
        }
        return result;
    }

    private static void refreshEffectiveState(ServerWorld world, @Nullable BlockPos mainPos) {
        if (world == null || mainPos == null || !world.isLoaded(mainPos)) return;
        BlockState mainState = world.getBlockState(mainPos);
        if (!supports(mainState)) return;

        Data saved = data(world);
        setEffectiveDisabled(world, mainPos, saved.isFunctional(mainPos), saved.isVisual(mainPos));
    }

    private static void setEffectiveDisabled(ServerWorld world, BlockPos mainPos, boolean functionallyDisabled, boolean visuallyDisabled) {
        if (world == null || mainPos == null || !world.isLoaded(mainPos)) return;
        BlockState mainState = world.getBlockState(mainPos);
        if (!supports(mainState)) return;
        Block block = mainState.getBlock();
        List<BlockPos> parts = allParts(world, mainPos);
        for (BlockPos part : parts) {
            if (!world.isLoaded(part)) return;
        }

        for (BlockPos part : parts) {
            BlockState state = world.getBlockState(part);
            if (!state.is(block) || !state.hasProperty(DISABLED) || !state.hasProperty(VISUALLY_DISABLED)) continue;
            boolean wasFunctionallyDisabled = state.getValue(DISABLED);
            BlockState next = normalizeForDisabled(state, functionallyDisabled)
                    .setValue(DISABLED, functionallyDisabled)
                    .setValue(VISUALLY_DISABLED, visuallyDisabled);
            boolean antlinePart = state.getBlock() instanceof AntlineBlock;

            /* Visual-only disable changes appearance without touching Antline/device logic. */
            if (!next.equals(state)) world.setBlock(part, next, antlinePart ? 2 : 3);
            if (antlinePart) {
                AntlineBlock antline = (AntlineBlock)state.getBlock();
                if (functionallyDisabled) deactivateAntline(world, part, antline);
                else if (wasFunctionallyDisabled) reactivateAntline(world, part, antline);
            } else if (!functionallyDisabled && wasFunctionallyDisabled) {
                reactivateAntlineDevice(world, part, world.getBlockState(part));
            }
        }

        /* Do not send generic neighbor updates for Antlines here. */
        if (!(block instanceof AntlineBlock)) {
            Set<BlockPos> notify = new HashSet<>();
            for (BlockPos part : parts) {
                notify.add(part);
                for (Direction direction : Direction.values()) notify.add(part.relative(direction));
            }
            for (BlockPos updatePos : notify) {
                if (!world.isLoaded(updatePos)) continue;
                BlockState updateState = world.getBlockState(updatePos);
                world.updateNeighborsAt(updatePos, updateState.getBlock());
            }
        }
    }

    private static BlockState normalizeForDisabled(BlockState state, boolean disabled) {
        if (!disabled) return state;
        Block block = state.getBlock();
        if (block instanceof SuperButtonBlock) {
            if (state.hasProperty(SuperButtonBlock.PRESSED)) state = state.setValue(SuperButtonBlock.PRESSED, false);
            if (state.hasProperty(SuperButtonBlock.ACTIVE)) state = state.setValue(SuperButtonBlock.ACTIVE, false);
        } else if (block instanceof StandingButtonBlock) {
            if (state.hasProperty(StandingButtonBlock.PRESSED)) state = state.setValue(StandingButtonBlock.PRESSED, false);
            if (state.hasProperty(StandingButtonBlock.ACTIVE)) state = state.setValue(StandingButtonBlock.ACTIVE, false);
        } else if (block instanceof CubeDropperBlock) {
            if (state.hasProperty(CubeDropperBlock.OPEN)) state = state.setValue(CubeDropperBlock.OPEN, false);
        } else if (block instanceof ChamberDoorBlock) {
            if (state.hasProperty(ChamberDoorBlock.OPEN)) state = state.setValue(ChamberDoorBlock.OPEN, false);
        } else if (block instanceof AntlineEncoderBlock) {
            if (state.hasProperty(AntlineEncoderBlock.POWERED)) state = state.setValue(AntlineEncoderBlock.POWERED, false);
        } else if (block instanceof AntlineDecoderBlock) {
            if (state.hasProperty(AntlineDecoderBlock.ACTIVATED)) state = state.setValue(AntlineDecoderBlock.ACTIVATED, false);
        } else if (block instanceof AntlineTimerBlock) {
            if (state.hasProperty(AntlineOutput.ACTIVATED)) state = state.setValue(AntlineOutput.ACTIVATED, false);
            if (state.hasProperty(AntlineTimerBlock.TIMER)) state = state.setValue(AntlineTimerBlock.TIMER, 9);
        } else if (block instanceof AntlineIndicatorBlock) {
            if (state.hasProperty(AntlineOutput.ACTIVATED)) state = state.setValue(AntlineOutput.ACTIVATED, false);
        }
        return state;
    }

    private static void deactivateAntline(ServerWorld world, BlockPos pos, AntlineBlock block) {
        if (!(world.getBlockEntity(pos) instanceof AntlineTileEntity)) return;
        AntlineTileEntity tile = (AntlineTileEntity)world.getBlockEntity(pos);

        // A disabled Antline is an electrical break, not merely a gray active wire.
        for (AntlineTileEntity.Side side : tile.getSideMap().values()) {
            if (side == null || side.isEmpty()) continue;
            Direction sideDir = side.toDirection();
            for (Direction connectionDirection : side.absoluteConnections()) {
                if (connectionDirection.getAxis() == sideDir.getAxis()) continue;

                AntlineBlock.ConnectionType type = AntlineBlock.getConnectionType(
                        world, pos, sideDir, connectionDirection, 20);
                if (type == AntlineBlock.ConnectionType.NONE || type == AntlineBlock.ConnectionType.SELF) continue;

                if (type == AntlineBlock.ConnectionType.ELEMENT) {
                    BlockPos elementPos = pos.relative(connectionDirection);
                    BlockState elementState = world.getBlockState(elementPos);
                    if (elementState.getBlock() instanceof AntlineActivated) {
                        ((AntlineActivated)elementState.getBlock()).onAntlineActivation(
                                false, elementState, world, elementPos);
                    }
                    continue;
                }

                BlockPos friendPos;
                Direction friendSide;
                Direction friendOrigin;
                if (type == AntlineBlock.ConnectionType.ADJACENT) {
                    friendPos = pos.relative(connectionDirection);
                    friendSide = sideDir;
                    friendOrigin = connectionDirection.getOpposite();
                } else { // CORNER.
                    friendPos = pos.relative(connectionDirection).relative(sideDir);
                    friendSide = connectionDirection.getOpposite();
                    friendOrigin = sideDir.getOpposite();
                }

                if (!(world.getBlockEntity(friendPos) instanceof AntlineTileEntity)) continue;
                AntlineTileEntity friend = (AntlineTileEntity)world.getBlockEntity(friendPos);
                AntlineTileEntity.Side friendLine = friend.getSideMap().get(friendSide);
                if (friendLine == null || friendLine.isEmpty()) continue;
                block.recursiveSignalChain(world, friendLine, friendPos, friendOrigin, false, 0);
            }

            side.setActive(false);
            block.sendUpdatePacket(world, pos, sideDir, tile);
        }
        tile.setChanged();
        world.sendBlockUpdated(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
    }

    /** Restore the current live input when a disabled antline device is turned back on. */
    private static void reactivateAntlineDevice(ServerWorld world, BlockPos pos, BlockState state) {
        if (state == null) return;
        Block block = state.getBlock();
        if (block instanceof AntlineEncoderBlock && state.hasProperty(AntlineEncoderBlock.POWERED)) {
            boolean powered = world.hasNeighborSignal(pos);
            if (state.getValue(AntlineEncoderBlock.POWERED) != powered) {
                state = state.setValue(AntlineEncoderBlock.POWERED, powered);
                world.setBlock(pos, state, 3);
            }
        }
        if (block instanceof AntlineActivated) {
            ((AntlineActivated)block).updateAntlineActivation(world.getBlockState(pos), world, pos);
        }
    }

    /** Re-enable the electrical state without touching the saved physical line connections. */
    private static void reactivateAntline(ServerWorld world, BlockPos pos, AntlineBlock block) {
        if (!(world.getBlockEntity(pos) instanceof AntlineTileEntity)) return;
        AntlineTileEntity tile = (AntlineTileEntity)world.getBlockEntity(pos);
        for (AntlineTileEntity.Side side : tile.getSideMap().values()) {
            if (side == null || side.isEmpty()) continue;
            if (side.isActive()) continue;

            Direction sideDir = side.toDirection();
            boolean foundLiveInput = false;

            for (Direction connectionDirection : side.absoluteConnections()) {
                if (connectionDirection.getAxis() == sideDir.getAxis()) continue;

                AntlineBlock.ConnectionType type = AntlineBlock.getConnectionType(
                        world, pos, sideDir, connectionDirection, 20);
                if (type == AntlineBlock.ConnectionType.NONE || type == AntlineBlock.ConnectionType.SELF) continue;

                if (type == AntlineBlock.ConnectionType.ELEMENT) {
                    BlockPos elementPos = pos.relative(connectionDirection);
                    BlockState elementState = world.getBlockState(elementPos);
                    Block elementBlock = elementState.getBlock();
                    if (elementBlock instanceof net.portalmod.common.sorted.antline.AntlineActivator
                            && ((net.portalmod.common.sorted.antline.AntlineActivator)elementBlock)
                            .isAntlineActive(elementState)) {
                        block.recursiveSignalChain(world, side, pos, connectionDirection, true, 0);
                        foundLiveInput = true;
                        break;
                    }
                    continue;
                }

                BlockPos friendPos;
                Direction friendSide;
                if (type == AntlineBlock.ConnectionType.ADJACENT) {
                    friendPos = pos.relative(connectionDirection);
                    friendSide = sideDir;
                } else { // CORNER.
                    friendPos = pos.relative(connectionDirection).relative(sideDir);
                    friendSide = connectionDirection.getOpposite();
                }

                if (!(world.getBlockEntity(friendPos) instanceof AntlineTileEntity)) continue;
                AntlineTileEntity friend = (AntlineTileEntity)world.getBlockEntity(friendPos);
                AntlineTileEntity.Side friendLine = friend.getSideMap().get(friendSide);
                if (friendLine != null && !friendLine.isEmpty() && friendLine.isActive()) {
                    block.recursiveSignalChain(world, side, pos, connectionDirection, true, 0);
                    foundLiveInput = true;
                    break;
                }
            }

            if (!foundLiveInput) {
                side.setActive(false);
                block.sendUpdatePacket(world, pos, sideDir, tile);
            }
        }
        tile.setChanged();
        world.sendBlockUpdated(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
    }

    public static String displayName(BlockState state) {
        if (state == null) return "Test Element";
        Block block = state.getBlock();
        if (block instanceof SuperButtonBlock) return "Super Button";
        if (block instanceof StandingButtonBlock) return "Standing Button";
        if (block instanceof CubeDropperBlock) return "Cube Dropper";
        if (block instanceof AntlineBlock) return "Antline";
        String name = block.getClass().getName();
        if (name.equals("net.portalmod.common.sorted.antline.indicator.AntlineEncoderBlock")) return "Antline Encoder";
        if (name.equals("net.portalmod.common.sorted.antline.indicator.AntlineDecoderBlock")) return "Antline Decoder";
        if (name.equals("net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock")) return "Antline Indicator";
        if (name.equals("net.portalmod.common.sorted.antline.indicator.AntlineTimerBlock")) return "Antline Timer";
        if (block instanceof FaithPlateBlock) return "Faith Plate";
        if (block instanceof ChamberDoorBlock) return "Chamber Door";
        return "Test Element";
    }

    private static Data data(ServerWorld world) {
        return world.getDataStorage().computeIfAbsent(Data::new, DATA_NAME);
    }

    private static final class Data extends WorldSavedData {
        private static final String LEGACY_MANUAL_NBT = "ManualDisabled";
        private static final String FUNCTIONAL_NBT = "FunctionallyDisabled";
        private static final String VISUAL_NBT = "VisuallyDisabled";
        private final Set<Long> functionallyDisabled = new LinkedHashSet<>();
        private final Set<Long> visuallyDisabled = new LinkedHashSet<>();

        private Data() {
            super(DATA_NAME);
        }

        private boolean isFunctional(BlockPos pos) {
            return pos != null && functionallyDisabled.contains(pos.asLong());
        }

        private boolean isVisual(BlockPos pos) {
            return pos != null && visuallyDisabled.contains(pos.asLong());
        }

        private void setFunctional(BlockPos pos, boolean value) {
            if (pos == null) return;
            boolean changed = value ? functionallyDisabled.add(pos.asLong()) : functionallyDisabled.remove(pos.asLong());
            if (changed) setDirty();
        }

        private void setVisual(BlockPos pos, boolean value) {
            if (pos == null) return;
            boolean changed = value ? visuallyDisabled.add(pos.asLong()) : visuallyDisabled.remove(pos.asLong());
            if (changed) setDirty();
        }

        private void remove(BlockPos pos) {
            if (pos == null) return;
            long key = pos.asLong();
            boolean changed = functionallyDisabled.remove(key);
            changed |= visuallyDisabled.remove(key);
            if (changed) setDirty();
        }

        @Override
        public void load(CompoundNBT nbt) {
            functionallyDisabled.clear();
            visuallyDisabled.clear();
            boolean hasSplitState = nbt.contains(FUNCTIONAL_NBT, 9) || nbt.contains(VISUAL_NBT, 9);
            if (hasSplitState) {
                ListNBT functional = nbt.getList(FUNCTIONAL_NBT, 4);
                for (int i = 0; i < functional.size(); i++) functionallyDisabled.add(((net.minecraft.nbt.LongNBT)functional.get(i)).getAsLong());
                ListNBT visual = nbt.getList(VISUAL_NBT, 4);
                for (int i = 0; i < visual.size(); i++) visuallyDisabled.add(((net.minecraft.nbt.LongNBT)visual.get(i)).getAsLong());
            } else {
                // Pre-v262 Disabled meant both behavior and gray/off visuals. Preserve that exactly.
                ListNBT legacy = nbt.getList(LEGACY_MANUAL_NBT, 4);
                for (int i = 0; i < legacy.size(); i++) {
                    long value = ((net.minecraft.nbt.LongNBT)legacy.get(i)).getAsLong();
                    functionallyDisabled.add(value);
                    visuallyDisabled.add(value);
                }
            }
        }

        @Override
        public CompoundNBT save(CompoundNBT nbt) {
            ListNBT functional = new ListNBT();
            for (long value : functionallyDisabled) functional.add(net.minecraft.nbt.LongNBT.valueOf(value));
            nbt.put(FUNCTIONAL_NBT, functional);
            ListNBT visual = new ListNBT();
            for (long value : visuallyDisabled) visual.add(net.minecraft.nbt.LongNBT.valueOf(value));
            nbt.put(VISUAL_NBT, visual);
            // Do not write the legacy combined or removed Adjacent fields.
            return nbt;
        }
    }
}
