package net.glacier.util;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.fizzler.Fizzler;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Hammer configuration bridge for every PortalMod/Glacier block that participates in PortalMod's Fizzler scan. */
public final class FizzlerPortalResetConfiguration {
    public static final String TARGET_FIZZLER_NBT = "TargetFizzlerPortalReset";
    public static final String TARGET_POS_NBT = "FizzlerPortalResetPos";
    public static final String RESET_MASK_NBT = "FizzlerPortalResetMask";
    private static final String TILE_MASK_NBT = "GlacierFizzlerPortalResetMask";
    private static final int MAX_COMPONENT_BLOCKS = 192;

    private static final Map<World, Map<Long, Long>> CONTROLLER_CACHE =
            Collections.synchronizedMap(new WeakHashMap<World, Map<Long, Long>>());

    private FizzlerPortalResetConfiguration() {}

    public static boolean isFizzler(World world, BlockPos pos) {
        return world != null && pos != null && world.getBlockState(pos).getBlock() instanceof Fizzler;
    }

    public static CompoundNBT snapshot(World world, BlockPos pos) {
        if (!isFizzler(world, pos)) return null;
        CompoundNBT data = new CompoundNBT();
        data.putInt("EntityId", -1);
        data.putBoolean(TARGET_FIZZLER_NBT, true);
        data.putLong(TARGET_POS_NBT, pos.asLong());
        data.putInt(RESET_MASK_NBT, readMask(world, pos));
        return data;
    }

    public static int readMask(World world, BlockPos pos) {
        TileEntity controller = findController(world, pos);
        if (controller == null) return ClipbrushZoneConfiguration.ALL_PORTALS_MASK;
        CompoundNBT forgeData = controller.getTileData();
        if (!forgeData.contains(TILE_MASK_NBT, 3)) return ClipbrushZoneConfiguration.ALL_PORTALS_MASK;
        return ClipbrushZoneConfiguration.sanitizeMask(forgeData.getInt(TILE_MASK_NBT));
    }

    public static void apply(World world, BlockPos pos, int requestedMask) {
        if (world == null || pos == null || world.isClientSide || !isFizzler(world, pos)) return;
        int mask = ClipbrushZoneConfiguration.sanitizeMask(requestedMask);
        writeMaskToConnectedEmitters(world, pos, mask);
    }

    public static void apply(World world, CompoundNBT data) {
        if (world == null || data == null || !data.getBoolean(TARGET_FIZZLER_NBT)) return;
        BlockPos pos = BlockPos.of(data.getLong(TARGET_POS_NBT));
        if (!isFizzler(world, pos)) return;
        int mask = data.contains(RESET_MASK_NBT, 3)
                ? ClipbrushZoneConfiguration.sanitizeMask(data.getInt(RESET_MASK_NBT))
                : ClipbrushZoneConfiguration.ALL_PORTALS_MASK;
        apply(world, pos, mask);
    }


    private static void writeMaskToConnectedEmitters(World world, BlockPos start, int mask) {
        Block startBlock = world.getBlockState(start).getBlock();
        Package blockPackage = startBlock.getClass().getPackage();
        String family = blockPackage == null ? "" : blockPackage.getName();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        queue.add(start);
        visited.add(start.asLong());
        long firstController = Long.MIN_VALUE;

        while (!queue.isEmpty() && visited.size() <= MAX_COMPONENT_BLOCKS) {
            BlockPos pos = queue.removeFirst();
            TileEntity tile = world.getBlockEntity(pos);
            BlockState state = world.getBlockState(pos);
            if (tile != null && state.getBlock() instanceof Fizzler) {
                tile.getTileData().putInt(TILE_MASK_NBT, mask);
                tile.setChanged();
                world.sendBlockUpdated(pos, state, state, 3);
                if (firstController == Long.MIN_VALUE) firstController = pos.asLong();

                // Powered-off fizzlers remove their field blocks, so the two emitters are no longer adjacent through Fizzler blocks.
                BlockPos opposite = findOppositeEmitter(world, pos, state, family);
                if (opposite != null && visited.add(opposite.asLong())) queue.addLast(opposite);
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                long key = next.asLong();
                if (!visited.add(key)) continue;
                Block block = world.getBlockState(next).getBlock();
                if (!(block instanceof Fizzler)) continue;
                Package nextPackage = block.getClass().getPackage();
                String nextFamily = nextPackage == null ? "" : nextPackage.getName();
                if (!family.equals(nextFamily)) continue;
                queue.addLast(next);
            }
        }

        if (firstController != Long.MIN_VALUE) {
            Map<Long, Long> cache = cacheFor(world);
            for (Long visitedPos : visited) cache.put(visitedPos, firstController);
        }
    }

    private static BlockPos findOppositeEmitter(World world, BlockPos origin, BlockState originState, String family) {
        if (originState == null || !originState.hasProperty(BlockStateProperties.FACING)) return null;
        Direction facing = originState.getValue(BlockStateProperties.FACING);
        for (int distance = 1; distance <= 16; distance++) {
            BlockPos candidatePos = origin.relative(facing, distance);
            BlockState candidateState = world.getBlockState(candidatePos);
            Block candidateBlock = candidateState.getBlock();
            if (!(candidateBlock instanceof Fizzler) || !candidateState.hasProperty(BlockStateProperties.FACING)) continue;
            Package candidatePackage = candidateBlock.getClass().getPackage();
            String candidateFamily = candidatePackage == null ? "" : candidatePackage.getName();
            if (!family.equals(candidateFamily) || candidateState.getValue(BlockStateProperties.FACING) != facing.getOpposite()) continue;
            if (world.getBlockEntity(candidatePos) != null) return candidatePos;
        }
        return null;
    }

    private static TileEntity findController(World world, BlockPos start) {
        if (!isFizzler(world, start)) return null;

        Long cachedPos = cachedController(world, start.asLong());
        if (cachedPos != null) {
            BlockPos controllerPos = BlockPos.of(cachedPos);
            TileEntity cached = world.getBlockEntity(controllerPos);
            if (cached != null && world.getBlockState(controllerPos).getBlock() instanceof Fizzler) return cached;
            removeCachedController(world, start.asLong());
        }

        TileEntity direct = world.getBlockEntity(start);
        if (direct != null) {
            cacheController(world, start.asLong(), start.asLong());
            return direct;
        }

        Block startBlock = world.getBlockState(start).getBlock();
        Package blockPackage = startBlock.getClass().getPackage();
        String family = blockPackage == null ? "" : blockPackage.getName();

        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        queue.add(start);
        visited.add(start.asLong());
        TileEntity found = null;

        while (!queue.isEmpty() && visited.size() <= MAX_COMPONENT_BLOCKS) {
            BlockPos pos = queue.removeFirst();
            TileEntity tile = world.getBlockEntity(pos);
            if (tile != null && world.getBlockState(pos).getBlock() instanceof Fizzler) {
                found = tile;
                break;
            }

            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                long key = next.asLong();
                if (!visited.add(key)) continue;
                Block block = world.getBlockState(next).getBlock();
                if (!(block instanceof Fizzler)) continue;
                Package nextPackage = block.getClass().getPackage();
                String nextFamily = nextPackage == null ? "" : nextPackage.getName();
                if (!family.equals(nextFamily)) continue;
                queue.addLast(next);
            }
        }

        if (found != null) {
            long controller = found.getBlockPos().asLong();
            Map<Long, Long> cache = cacheFor(world);
            for (Long visitedPos : visited) cache.put(visitedPos, controller);
        }
        return found;
    }

    private static Map<Long, Long> cacheFor(World world) {
        synchronized (CONTROLLER_CACHE) {
            return CONTROLLER_CACHE.computeIfAbsent(world, ignored -> new HashMap<>());
        }
    }

    private static Long cachedController(World world, long pos) {
        synchronized (CONTROLLER_CACHE) {
            Map<Long, Long> cache = CONTROLLER_CACHE.get(world);
            return cache == null ? null : cache.get(pos);
        }
    }

    private static void cacheController(World world, long pos, long controller) {
        cacheFor(world).put(pos, controller);
    }

    private static void removeCachedController(World world, long pos) {
        synchronized (CONTROLLER_CACHE) {
            Map<Long, Long> cache = CONTROLLER_CACHE.get(world);
            if (cache != null) cache.remove(pos);
        }
    }
}
