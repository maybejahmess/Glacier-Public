package net.glacier.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFaceBlock;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.Property;
import net.minecraft.state.properties.AttachFace;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.secondaryinputindicator.LinkageIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.LinkedDualInputIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.LinkedSecondaryInputIndicatorBlock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/** Resolves Linkage Indicator groups without invoking emitter methods itself. */
public final class LinkageIndicatorHelper {
    private static final int MAX_LINKED_EMITTERS = 10;
    private static final int MAX_SCAN_DISTANCE = 16;

    /** Linked indicators cache custom-emitter group membership while the indicator block exists. */
    private static final Map<World, Map<BlockPos, LinkageGroup>> LINKAGE_GROUPS = new WeakHashMap<>();

    private LinkageIndicatorHelper() {}

    /** Removes cached linked-indicator ownership when the indicator is broken/replaced. */
    public static void removeIndicator(World world, BlockPos indicatorPos) {
        if (world == null || indicatorPos == null) return;
        Map<BlockPos, LinkageGroup> groups = LINKAGE_GROUPS.get(world);
        if (groups != null) {
            groups.remove(indicatorPos);
            if (groups.isEmpty()) LINKAGE_GROUPS.remove(world);
        }
    }



    /** Returns the linked power/on-off output for the custom emitter group. */
    public static Boolean getLinkedDesiredActive(World world, TileEntity emitter) {
        if (world == null || emitter == null) return null;

        PairInfo current = findPair(world, emitter.getBlockPos());
        if (current == null || current.isSensor) {
            return null;
        }

        AntlineIndicatorOutputConfiguration.Category category =
                AntlineIndicatorOutputConfiguration.categoryForTarget(emitter);
        Boolean cached = readCachedPowerOutput(world, current.key, category);
        if (cached != null) return cached;

        refreshVisibleGroups(world, current);
        return readCachedPowerOutput(world, current.key, category);
    }

    /** Returns the linked mode-switch output for Combination Fizzlers. */
    public static Boolean getLinkedModeSwitchActive(World world, TileEntity emitter) {
        if (world == null || emitter == null) return null;

        PairInfo current = findPair(world, emitter.getBlockPos());
        if (current == null || current.isSensor) {
            return null;
        }

        AntlineIndicatorOutputConfiguration.Category category =
                AntlineIndicatorOutputConfiguration.categoryForTarget(emitter);
        Boolean cached = readCachedModeOutput(world, current.key, category);
        if (cached != null) return cached;

        refreshVisibleGroups(world, current);
        return readCachedModeOutput(world, current.key, category);
    }

    /** Direct Linkage Indicator power output for one non-sensor emitter pair. */
    public static Boolean getDirectCustomDesiredActive(World world, TileEntity emitter) {
        if (world == null || emitter == null) return null;

        PairInfo pair = findPair(world, emitter.getBlockPos());
        if (pair == null || pair.isSensor) return null;

        boolean hasPowerProvider = false;
        boolean allPowered = true;
        AntlineIndicatorOutputConfiguration.Category category =
                AntlineIndicatorOutputConfiguration.categoryForTarget(emitter);
        for (BlockPos indicatorPos : findLinkedIndicators(world, pair)) {
            if (!AntlineIndicatorOutputConfiguration.allows(world, indicatorPos, category)) continue;
            BlockState indicatorState = world.getBlockState(indicatorPos);
            Boolean output = readPowerOutput(indicatorState, world, indicatorPos);
            if (output == null) continue;
            hasPowerProvider = true;
            if (!output) allPowered = false;
        }
        return hasPowerProvider ? allPowered : null;
    }


    private static Boolean readCachedPowerOutput(World world, BlockPos memberKey, AntlineIndicatorOutputConfiguration.Category category) {
        Map<BlockPos, LinkageGroup> groups = LINKAGE_GROUPS.get(world);
        if (groups == null || groups.isEmpty()) return null;

        List<BlockPos> stale = new ArrayList<>();
        boolean hasPowerProvider = false;
        boolean allPowered = true;

        for (Map.Entry<BlockPos, LinkageGroup> entry : groups.entrySet()) {
            LinkageGroup group = entry.getValue();
            BlockState indicatorState = world.getBlockState(group.indicatorPos);
            Block indicatorBlock = indicatorState.getBlock();
            if (!isLinkedIndicatorBlock(indicatorBlock)) {
                stale.add(entry.getKey());
                continue;
            }
            if (!group.members.contains(memberKey)) {
                continue;
            }
            if (!AntlineIndicatorOutputConfiguration.allows(world, group.indicatorPos, category)) continue;

            Boolean output = readPowerOutput(indicatorState, world, group.indicatorPos);
            if (output != null) {
                hasPowerProvider = true;
                if (!output) allPowered = false;
            }
        }

        for (BlockPos key : stale) groups.remove(key);
        return hasPowerProvider ? allPowered : null;
    }

    private static Boolean readCachedModeOutput(World world, BlockPos memberKey, AntlineIndicatorOutputConfiguration.Category category) {
        Map<BlockPos, LinkageGroup> groups = LINKAGE_GROUPS.get(world);
        if (groups == null || groups.isEmpty()) return null;

        List<BlockPos> stale = new ArrayList<>();
        boolean hasModeProvider = false;
        boolean allModePowered = true;

        for (Map.Entry<BlockPos, LinkageGroup> entry : groups.entrySet()) {
            LinkageGroup group = entry.getValue();
            BlockState indicatorState = world.getBlockState(group.indicatorPos);
            Block indicatorBlock = indicatorState.getBlock();
            if (!isLinkedIndicatorBlock(indicatorBlock)) {
                stale.add(entry.getKey());
                continue;
            }
            if (!group.members.contains(memberKey)) {
                continue;
            }
            if (!AntlineIndicatorOutputConfiguration.allows(world, group.indicatorPos, category)) continue;

            Boolean output = readModeOutput(indicatorState, world, group.indicatorPos);
            if (output != null) {
                hasModeProvider = true;
                if (!output) allModePowered = false;
            }
        }

        for (BlockPos key : stale) groups.remove(key);
        return hasModeProvider ? allModePowered : null;
    }

    private static Boolean readPowerOutput(BlockState indicatorState, World world, BlockPos indicatorPos) {
        Block block = indicatorState.getBlock();
        if (block instanceof LinkedDualInputIndicatorBlock) {
            LinkedDualInputIndicatorBlock dual = (LinkedDualInputIndicatorBlock) block;
            return dual.hasPowerControlConnection(indicatorState, world, indicatorPos)
                    ? dual.isPowerControlActive(indicatorState, world, indicatorPos)
                    : null;
        }
        if (block instanceof LinkageIndicatorBlock) {
            return ((LinkageIndicatorBlock) block).isActive(indicatorState);
        }
        return null;
    }

    private static Boolean readModeOutput(BlockState indicatorState, World world, BlockPos indicatorPos) {
        Block block = indicatorState.getBlock();
        if (block instanceof LinkedDualInputIndicatorBlock) {
            LinkedDualInputIndicatorBlock dual = (LinkedDualInputIndicatorBlock) block;
            return dual.hasModeSwitchConnection(indicatorState, world, indicatorPos)
                    ? dual.isModeSwitchActive(indicatorState, world, indicatorPos)
                    : null;
        }
        if (block instanceof LinkedSecondaryInputIndicatorBlock) {
            LinkedSecondaryInputIndicatorBlock secondary = (LinkedSecondaryInputIndicatorBlock) block;
            return secondary.hasModeSwitchConnection(indicatorState, world, indicatorPos)
                    ? secondary.isModeSwitchActive(indicatorState, world, indicatorPos)
                    : null;
        }
        return null;
    }


    /** Rebuilds one group at the moment the Linkage Indicator receives an antline state change so the complete linked custom-emitter component is cached. */
    public static void rebuildFromIndicator(World world, BlockPos indicatorPos) {
        if (world == null || indicatorPos == null || world.isClientSide) return;
        if (!isLinkedIndicatorBlock(world.getBlockState(indicatorPos).getBlock())) return;

        PairInfo root = findAttachedPair(world, indicatorPos);
        Map<BlockPos, LinkageGroup> groups = LINKAGE_GROUPS.computeIfAbsent(world, ignored -> new LinkedHashMap<>());
        if (root == null || root.isSensor) {
            groups.remove(indicatorPos);
            return;
        }

        Set<PairInfo> controlled = collectComponent(world, root, MAX_LINKED_EMITTERS, true);
        LinkedHashSet<BlockPos> members = new LinkedHashSet<>();
        for (PairInfo pair : controlled) {
            if (!pair.isSensor) members.add(pair.key);
        }
        groups.put(indicatorPos.immutable(), new LinkageGroup(indicatorPos, members));
    }

    private static PairInfo findAttachedPair(World world, BlockPos indicatorPos) {
        LinkedHashSet<PairInfo> candidates = new LinkedHashSet<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    PairInfo pair = findPair(world, indicatorPos.offset(dx, dy, dz));
                    if (pair != null) candidates.add(pair);
                }
            }
        }
        List<PairInfo> ordered = new ArrayList<>(candidates);
        ordered.sort(PAIR_ORDER);
        for (PairInfo pair : ordered) {
            if (findLinkedIndicators(world, pair).contains(indicatorPos)) return pair;
        }
        return null;
    }

    private static void refreshVisibleGroups(World world, PairInfo current) {
        Set<PairInfo> fullComponent = collectComponent(world, current, 96);
        Map<BlockPos, PairInfo> roots = new LinkedHashMap<>();
        for (PairInfo pair : fullComponent) {
            for (BlockPos indicatorPos : findLinkedIndicators(world, pair)) {
                roots.put(indicatorPos.immutable(), pair);
            }
        }

        if (roots.isEmpty()) return;
        Map<BlockPos, LinkageGroup> groups = LINKAGE_GROUPS.computeIfAbsent(world, ignored -> new LinkedHashMap<>());
        for (Map.Entry<BlockPos, PairInfo> entry : roots.entrySet()) {
            Set<PairInfo> controlled = collectComponent(world, entry.getValue(), MAX_LINKED_EMITTERS, true);
            LinkedHashSet<BlockPos> members = new LinkedHashSet<>();
            for (PairInfo pair : controlled) {
                if (!pair.isSensor) members.add(pair.key);
            }
            groups.put(entry.getKey().immutable(), new LinkageGroup(entry.getKey(), members));
        }
    }



    /** Direct-only sensor lookup. */
    public static Boolean getDirectDesiredActive(World world, TileEntity emitter) {
        if (world == null || emitter == null) return null;
        PairInfo pair = findPair(world, emitter.getBlockPos());
        if (pair == null || !pair.isSensor) return null;

        BlockPos emitterLower = lowerPos(world.getBlockState(emitter.getBlockPos()), emitter.getBlockPos());
        if (!pair.controller.equals(emitterLower)) return null;

        AntlineIndicatorOutputConfiguration.Category category =
                AntlineIndicatorOutputConfiguration.categoryForTarget(emitter);
        for (BlockPos indicatorPos : findLinkedIndicators(world, pair)) {
            if (!AntlineIndicatorOutputConfiguration.allows(world, indicatorPos, category)) continue;
            BlockState indicatorState = world.getBlockState(indicatorPos);
            Boolean output = readPowerOutput(indicatorState, world, indicatorPos);
            if (output != null) return output;
        }
        return null;
    }

    private static boolean isLinkedIndicatorBlock(Block block) {
        return block instanceof LinkageIndicatorBlock
                || block instanceof LinkedSecondaryInputIndicatorBlock
                || block instanceof LinkedDualInputIndicatorBlock;
    }

    private static Set<PairInfo> collectComponent(World world, PairInfo start, int limit) {
        return collectComponent(world, start, limit, false);
    }

    private static Set<PairInfo> collectComponent(World world, PairInfo start, int limit, boolean localStackOnly) {
        LinkedHashSet<PairInfo> visited = new LinkedHashSet<>();
        Queue<PairInfo> queue = new ArrayDeque<>();
        queue.add(start);

        while (!queue.isEmpty() && visited.size() < limit) {
            PairInfo current = queue.remove();
            if (!visited.add(current)) continue;

            List<PairInfo> neighbors = adjacentPairs(world, current, localStackOnly);
            neighbors.sort(PAIR_ORDER);
            for (PairInfo neighbor : neighbors) {
                if (!neighbor.isSensor && !visited.contains(neighbor)) queue.add(neighbor);
            }
        }
        return visited;
    }

    private static List<PairInfo> adjacentPairs(World world, PairInfo pair, boolean localStackOnly) {
        LinkedHashSet<PairInfo> result = new LinkedHashSet<>();
        for (BlockPos part : pair.parts(world)) {
            for (Direction direction : Direction.values()) {
                /* "Above/below" for a fizzler means along its own double-block axis, not always world Y. */
                if (localStackOnly && direction.getAxis() != pair.up.getAxis()) {
                    continue;
                }
                BlockPos next = part.relative(direction);
                PairInfo other = findPair(world, next);
                if (other != null && !other.equals(pair)) result.add(other);
            }
        }
        return new ArrayList<>(result);
    }

    /** Legacy plane-normal helper kept for older direct sensor logic. */
    private static Direction indicatorPlaneNormal(BlockState indicatorState) {
        if (indicatorState == null
                || !indicatorState.hasProperty(HorizontalFaceBlock.FACE)
                || !indicatorState.hasProperty(HorizontalFaceBlock.FACING)) {
            return null;
        }

        AttachFace attachFace = indicatorState.getValue(HorizontalFaceBlock.FACE);
        if (attachFace == AttachFace.FLOOR) return Direction.UP;
        if (attachFace == AttachFace.CEILING) return Direction.DOWN;
        return indicatorState.getValue(HorizontalFaceBlock.FACING);
    }

    private static Set<BlockPos> findLinkedIndicators(World world, PairInfo pair) {
        LinkedHashSet<BlockPos> result = new LinkedHashSet<>();
        TileEntity controllerTe = world.getBlockEntity(pair.controller);
        if (!(controllerTe instanceof IndicatorActivated)) return result;

        LinkedHashSet<BlockPos> candidates = new LinkedHashSet<>();
        addIndicatorPositions(candidates, (IndicatorActivated) controllerTe,
                world.getBlockState(pair.first), world, pair.first);
        addIndicatorPositions(candidates, (IndicatorActivated) controllerTe,
                world.getBlockState(pair.second), world, pair.second);

        for (BlockPos pos : candidates) {
            if (isLinkedIndicatorBlock(world.getBlockState(pos).getBlock())) {
                result.add(pos.immutable());
            }
        }
        return result;
    }

    private static void addIndicatorPositions(Set<BlockPos> out, IndicatorActivated activated,
                                              BlockState state, World world, BlockPos pos) {
        try {
            out.addAll(activated.getIndicatorPositions(state, world, pos));
        } catch (RuntimeException ignored) {
        }
    }

    /** Resolve any emitter half/end to one exact emitter span. */
    private static PairInfo findPair(World world, BlockPos rawPos) {
        BlockState rawState = world.getBlockState(rawPos);
        if (!isEmitter(rawState.getBlock())) return null;

        BlockPos first = lowerPos(rawState, rawPos);
        BlockState firstState = world.getBlockState(first);
        Direction facing = facing(firstState);
        Direction up = upperDirection(firstState);
        if (facing == null || up == null) return null;

        BlockPos second = null;
        for (int i = 1; i <= MAX_SCAN_DISTANCE; i++) {
            BlockPos test = first.relative(facing, i);
            BlockState lower = world.getBlockState(test);
            BlockState upper = world.getBlockState(test.relative(up));

            if (isOpposite(firstState, lower, facing)
                    && isUpperMate(lower, upper, up)) {
                second = lowerPos(lower, test);
                break;
            }

            if (blocksSearch(firstState, lower, upper)) break;
        }
        if (second == null) return null;

        TileEntity firstTe = world.getBlockEntity(first);
        TileEntity secondTe = world.getBlockEntity(second);
        BlockPos controller;
        if (firstTe instanceof IndicatorActivated && secondTe instanceof IndicatorActivated) {
            controller = POSITION_ORDER.compare(first, second) <= 0 ? first : second;
        } else if (firstTe instanceof IndicatorActivated) {
            controller = first;
        } else if (secondTe instanceof IndicatorActivated) {
            controller = second;
        } else {
            return null;
        }

        boolean sensor = firstState.getBlock().getClass().getSimpleName().contains("MoralitySensor");
        return new PairInfo(first, second, controller, up, sensor);
    }

    private static boolean isOpposite(BlockState source, BlockState candidate, Direction sourceFacing) {
        if (!isEmitter(candidate.getBlock())) return false;
        if (candidate.getBlock().getClass() != source.getBlock().getClass()) return false;
        if (facing(candidate) != sourceFacing.getOpposite()) return false;
        Boolean a = rotated(source);
        Boolean b = rotated(candidate);
        return a == null || b == null || a.equals(b);
    }

    private static boolean isUpperMate(BlockState lower, BlockState upper, Direction up) {
        if (upper.getBlock().getClass() != lower.getBlock().getClass()) return false;
        if (upper.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            return upper.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
        }
        return true;
    }

    private static boolean blocksSearch(BlockState source, BlockState lower, BlockState upper) {
        if (lower.getBlock().getClass() == source.getBlock().getClass()) return false;
        if (upper.getBlock().getClass() == source.getBlock().getClass()) return false;
        return !lower.getMaterial().isReplaceable() || !upper.getMaterial().isReplaceable();
    }

    private static BlockPos lowerPos(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof DoubleBlock) {
            return ((DoubleBlock) state.getBlock()).getMainPosition(state, pos);
        }
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            Direction up = upperDirection(state);
            return pos.relative(up.getOpposite());
        }
        return pos;
    }

    private static Direction facing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.FACING)) return state.getValue(BlockStateProperties.FACING);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return null;
    }

    private static Direction upperDirection(BlockState state) {
        if (state.getBlock() instanceof DoubleBlock) return ((DoubleBlock) state.getBlock()).getUpperDirection(state);
        return Direction.UP;
    }

    private static Boolean rotated(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof BooleanProperty && "rotated".equals(property.getName())) {
                return state.getValue((BooleanProperty) property);
            }
        }
        return null;
    }

    private static boolean isEmitter(Block block) {
        if (!(block instanceof DoubleBlock)) return false;

        // PortalMod's original Fizzler is a full linkage-group member too.
        String name = block.getClass().getSimpleName();
        return name.endsWith("EmitterBlock")
                && (name.contains("Fizzler") || name.contains("Field")
                || name.contains("Reset") || name.contains("MoralitySensor"));
    }

    private static final Comparator<BlockPos> POSITION_ORDER = new Comparator<BlockPos>() {
        @Override
        public int compare(BlockPos a, BlockPos b) {
            int x = Integer.compare(a.getX(), b.getX());
            if (x != 0) return x;
            int y = Integer.compare(a.getY(), b.getY());
            if (y != 0) return y;
            return Integer.compare(a.getZ(), b.getZ());
        }
    };

    private static final Comparator<PairInfo> PAIR_ORDER = new Comparator<PairInfo>() {
        @Override
        public int compare(PairInfo a, PairInfo b) {
            return POSITION_ORDER.compare(a.key, b.key);
        }
    };


    private static final class LinkageGroup {
        final BlockPos indicatorPos;
        final Set<BlockPos> members;

        LinkageGroup(BlockPos indicatorPos, Set<BlockPos> members) {
            this.indicatorPos = indicatorPos.immutable();
            this.members = new LinkedHashSet<>();
            for (BlockPos member : members) this.members.add(member.immutable());
        }
    }

    private static final class PairInfo {
        final BlockPos first;
        final BlockPos second;
        final BlockPos controller;
        final BlockPos key;
        final Direction up;
        final boolean isSensor;

        PairInfo(BlockPos first, BlockPos second, BlockPos controller, Direction up, boolean isSensor) {
            this.first = first.immutable();
            this.second = second.immutable();
            this.controller = controller.immutable();
            this.key = POSITION_ORDER.compare(first, second) <= 0 ? this.first : this.second;
            this.up = up;
            this.isSensor = isSensor;
        }

        List<BlockPos> parts(World world) {
            List<BlockPos> parts = new ArrayList<>();
            parts.add(first);
            parts.add(first.relative(up));
            parts.add(second);
            parts.add(second.relative(up));
            return parts;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof PairInfo && key.equals(((PairInfo) obj).key);
        }

        @Override
        public int hashCode() {
            return key.hashCode();
        }
    }
}
