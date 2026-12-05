package net.glacier.util;

import net.glacier.Glacier;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;
import net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.antline.indicator.TestElementActivator;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/** Persistent, per-placed-indicator output permissions. */
public final class AntlineIndicatorOutputConfiguration {
    public static final String TARGET_INDICATOR_NBT = "TargetAntlineIndicator";
    public static final String TARGET_POS_NBT = "TargetPos";
    public static final String OUTPUT_MASK_NBT = "IndicatorOutputMask";
    public static final String CLIPBRUSH_TOGGLE_MASK_NBT = "ClipbrushToggleMask";
    public static final String CLIPBRUSH_SUB_TOGGLE_MASK_NBT = "ClipbrushSubToggleMask";

    private static final String DATA_NAME = Glacier.MODID + "_indicator_output_filters";
    /** Client mirror populated by Glacier's small configuration sync packet. */
    private static final Map<World, Map<Long, Integer>> CLIENT_MASKS = new WeakHashMap<>();
    private static final Map<World, Map<Long, Integer>> CLIENT_CLIPBRUSH_TOGGLES = new WeakHashMap<>();
    private static final Map<World, Map<Long, Long>> CLIENT_CLIPBRUSH_SUB_TOGGLES = new WeakHashMap<>();

    private AntlineIndicatorOutputConfiguration() {}

    /** Categories currently controllable through PortalMod/Glacier indicators. */
    public enum Category {
        FIZZLERS_FIELDS(1 << 0, "Fizzlers / Fields"),
        DOORS(1 << 1, "Doors"),
        LASERS(1 << 2, "Lasers"),
        FAITH_PLATES(1 << 3, "Faith Plates"),
        CUBE_DROPPERS(1 << 4, "Cube Droppers"),
        AUTO_PORTALS(1 << 5, "Auto Portals"),
        CLIPBRUSH_ZONES(1 << 6, "Clipbrush Zones"),
        BATTERY_CHARGERS(1 << 7, "Battery Chargers"),
        ANTLINE_LOGIC(1 << 8, "Antline Logic"),
        OTHER(1 << 9, "Other Elements");

        public final int bit;
        public final String label;

        Category(int bit, String label) {
            this.bit = bit;
            this.label = label;
        }
    }


    public enum ClipbrushToggle {
        COLLISION(1 << 0, "Collision"),
        FOG(1 << 1, "Fog"),
        AIR_DRAIN(1 << 2, "Air Drain"),
        FORCE(1 << 3, "Force"),
        DARKNESS(1 << 4, "Darkness"),
        LIGHTING(1 << 5, "Lighting"),
        FIZZLE(1 << 6, "Fizzle"),
        RESET_PORTALS(1 << 7, "Reset Portals"),
        KILL(1 << 8, "Kill"),
        PORTAL_BLOCKING(1 << 9, "Portal Blocking");

        public final int bit;
        public final String label;
        ClipbrushToggle(int bit, String label) { this.bit = bit; this.label = label; }
    }


    // Fine-grained live Clipbrush gates. Parent categories still live in ClipbrushToggleMask for save compatibility.
    public static final long COLLISION_PLAYERS = 1L << 0;
    public static final long COLLISION_MOBS = 1L << 1;
    public static final long COLLISION_ITEMS = 1L << 2;
    public static final long COLLISION_LASERS = 1L << 3;
    public static final long COLLISION_CUBES = 1L << 4;
    public static final long COLLISION_TURRETS = 1L << 5;
    public static final long COLLISION_BULLETS = 1L << 6;
    public static final long COLLISION_PROJECTILES = 1L << 7;
    public static final long COLLISION_BOATS = 1L << 8;
    public static final long COLLISION_MINECARTS = 1L << 9;
    public static final long COLLISION_ARMOR_STANDS = 1L << 10;
    public static final long COLLISION_TNT = 1L << 11;
    public static final long COLLISION_XP = 1L << 12;
    public static final long COLLISION_ITEM_FRAMES = 1L << 13;
    public static final long COLLISION_FALLING_BLOCKS = 1L << 14;
    public static final long COLLISION_OTHER = 1L << 15;
    public static final long COLLISION_ALL = (1L << 16) - 1L;

    public static final long FORCE_PLAYERS = 1L << 16;
    public static final long FORCE_CUBES = 1L << 17;
    public static final long FORCE_MOBS = 1L << 18;
    public static final long FORCE_TEST_ELEMENTS = 1L << 19;
    public static final long FORCE_ITEMS = 1L << 20;
    public static final long FORCE_PROJECTILES = 1L << 21;
    public static final long FORCE_VEHICLES = 1L << 22;
    public static final long FORCE_OTHER = 1L << 23;
    public static final long FORCE_ALL = ((1L << 8) - 1L) << 16;

    public static final long KILL_PLAYERS = 1L << 24;
    public static final long KILL_CUBES = 1L << 25;
    public static final long KILL_MOBS = 1L << 26;
    public static final long KILL_TEST_ELEMENTS = 1L << 27;
    public static final long KILL_ITEMS = 1L << 28;
    public static final long KILL_PROJECTILES = 1L << 29;
    public static final long KILL_VEHICLES = 1L << 30;
    public static final long KILL_OTHER = 1L << 31;
    public static final long KILL_ALL = ((1L << 8) - 1L) << 24;

    public static final long FIZZLE_CUBES = 1L << 32;
    public static final long FIZZLE_ALL = FIZZLE_CUBES;
    public static final long RESET_PRIMARY = 1L << 33;
    public static final long RESET_SECONDARY = 1L << 34;
    public static final long RESET_TERTIARY = 1L << 39;
    public static final long RESET_ALL = RESET_PRIMARY | RESET_SECONDARY | RESET_TERTIARY;
    public static final long PORTAL_SHOT_PRIMARY = 1L << 35;
    public static final long PORTAL_SHOT_SECONDARY = 1L << 36;
    public static final long PORTAL_PLACE_PRIMARY = 1L << 37;
    public static final long PORTAL_PLACE_SECONDARY = 1L << 38;
    public static final long PORTAL_SHOT_TERTIARY = 1L << 40;
    public static final long PORTAL_PLACE_TERTIARY = 1L << 41;
    public static final long PORTAL_BLOCKING_ALL = PORTAL_SHOT_PRIMARY | PORTAL_SHOT_SECONDARY | PORTAL_SHOT_TERTIARY
            | PORTAL_PLACE_PRIMARY | PORTAL_PLACE_SECONDARY | PORTAL_PLACE_TERTIARY;
    public static final long ALL_CLIPBRUSH_SUB_TOGGLES = COLLISION_ALL | FORCE_ALL | KILL_ALL | FIZZLE_ALL | RESET_ALL | PORTAL_BLOCKING_ALL;

    public static long sanitizeClipbrushSubToggleMask(long mask) { return mask & ALL_CLIPBRUSH_SUB_TOGGLES; }

    public static long groupMask(ClipbrushToggle toggle) {
        if (toggle == null) return 0L;
        switch (toggle) {
            case COLLISION: return COLLISION_ALL;
            case FORCE: return FORCE_ALL;
            case FIZZLE: return FIZZLE_ALL;
            case RESET_PORTALS: return RESET_ALL;
            case KILL: return KILL_ALL;
            case PORTAL_BLOCKING: return PORTAL_BLOCKING_ALL;
            default: return 0L;
        }
    }

    public static int allClipbrushToggleMask() {
        int mask = 0;
        for (ClipbrushToggle toggle : ClipbrushToggle.values()) mask |= toggle.bit;
        return mask;
    }

    public static int sanitizeClipbrushToggleMask(int mask) { return mask & allClipbrushToggleMask(); }
    public static int allMask() {
        int mask = 0;
        for (Category category : Category.values()) mask |= category.bit;
        return mask;
    }

    public static boolean isIndicator(BlockState state) {
        return state != null && state.getBlock() instanceof AntlineIndicatorBlock;
    }

    /** Server-side snapshot sent to the Hammer GUI. */
    @Nullable
    public static CompoundNBT snapshot(World world, BlockPos pos) {
        if (world == null || pos == null || !isIndicator(world.getBlockState(pos))) return null;
        CompoundNBT data = new CompoundNBT();
        data.putBoolean(TARGET_INDICATOR_NBT, true);
        data.putLong(TARGET_POS_NBT, pos.asLong());
        data.putInt(OUTPUT_MASK_NBT, getMask(world, pos));
        data.putInt(CLIPBRUSH_TOGGLE_MASK_NBT, getClipbrushToggleMask(world, pos));
        data.putLong(CLIPBRUSH_SUB_TOGGLE_MASK_NBT, getEffectiveClipbrushSubToggleMask(world, pos));
        return data;
    }

    public static int sanitizeMask(int mask) {
        return mask & allMask();
    }

    public static int getMask(World world, BlockPos pos) {
        if (world == null || pos == null) return allMask();
        if (world.isClientSide) {
            Map<Long, Integer> masks = CLIENT_MASKS.get(world);
            return masks == null ? allMask() : masks.getOrDefault(pos.asLong(), allMask());
        }
        if (!(world instanceof ServerWorld)) return allMask();
        return data((ServerWorld)world).getMask(pos);
    }

    public static int getClipbrushToggleMask(World world, BlockPos pos) {
        if (world == null || pos == null) return 0;
        if (world.isClientSide) {
            Map<Long, Integer> masks = CLIENT_CLIPBRUSH_TOGGLES.get(world);
            return masks == null ? 0 : masks.getOrDefault(pos.asLong(), 0);
        }
        if (!(world instanceof ServerWorld)) return 0;
        return data((ServerWorld)world).getClipbrushToggleMask(pos);
    }

    public static long getClipbrushSubToggleMask(World world, BlockPos pos) {
        if (world == null || pos == null) return 0L;
        if (world.isClientSide) {
            Map<Long, Long> masks = CLIENT_CLIPBRUSH_SUB_TOGGLES.get(world);
            return masks == null ? 0L : masks.getOrDefault(pos.asLong(), 0L);
        }
        if (!(world instanceof ServerWorld)) return 0L;
        return data((ServerWorld)world).getClipbrushSubToggleMask(pos);
    }

    /** Old v261-v267 parent-only saves mean "all options in that parent" until the mapper edits the new submenu. */
    public static long getEffectiveClipbrushSubToggleMask(World world, BlockPos pos) {
        long raw = sanitizeClipbrushSubToggleMask(getClipbrushSubToggleMask(world, pos));
        int parents = getClipbrushToggleMask(world, pos);
        for (ClipbrushToggle toggle : ClipbrushToggle.values()) {
            long group = groupMask(toggle);
            if (group == 0L || (parents & toggle.bit) == 0) continue;
            if ((raw & group) == 0L) raw |= group;
        }
        return raw;
    }

    public static boolean controlsClipbrushSubToggle(World world, BlockPos pos, ClipbrushToggle parent, long optionBit) {
        if (optionBit == 0L) return true;
        return (getEffectiveClipbrushSubToggleMask(world, pos) & optionBit) != 0L;
    }

    public static void setClipbrushToggleMask(World world, BlockPos pos, int mask) {
        if (!(world instanceof ServerWorld) || pos == null) return;
        data((ServerWorld)world).setClipbrushToggleMask(pos, sanitizeClipbrushToggleMask(mask));
        BlockState state = world.getBlockState(pos);
        if (isIndicator(state)) world.updateNeighborsAt(pos, state.getBlock());
    }

    public static void setClipbrushSubToggleMask(World world, BlockPos pos, long mask) {
        if (!(world instanceof ServerWorld) || pos == null) return;
        data((ServerWorld)world).setClipbrushSubToggleMask(pos, sanitizeClipbrushSubToggleMask(mask));
        BlockState state = world.getBlockState(pos);
        if (isIndicator(state)) world.updateNeighborsAt(pos, state.getBlock());
    }

    public static void setMask(World world, BlockPos pos, int mask) {
        if (!(world instanceof ServerWorld) || pos == null) return;
        data((ServerWorld)world).setMask(pos, sanitizeMask(mask));

        // Tick-driven elements will notice on their next tick.
        BlockState state = world.getBlockState(pos);
        if (isIndicator(state)) world.updateNeighborsAt(pos, state.getBlock());
    }

    /** Remove a custom entry so a newly placed indicator starts with every output enabled. */
    public static void reset(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld) || pos == null) return;
        data((ServerWorld)world).reset(pos);
    }

    public static boolean allows(World world, BlockPos indicatorPos, Category category) {
        if (world == null || indicatorPos == null) return false;
        if (category == null) category = Category.OTHER;

        // Disabled Antline activators are physically present for rendering/connection purposes, but they must be completely absent from control logic.
        BlockState state = world.getBlockState(indicatorPos);
        if (state.getBlock() instanceof TestElementActivator
                && TestElementDisableConfiguration.isDisabled(state)) {
            return false;
        }

        return (getMask(world, indicatorPos) & category.bit) != 0;
    }

    public static boolean allows(World world, BlockPos indicatorPos, @Nullable Object target) {
        return allows(world, indicatorPos, categoryForTarget(target));
    }

    /** Filters an IndicatorActivated position list without changing PortalMod's upstream IndicatorActivated ABI. */
    public static List<BlockPos> filterPositions(World world, List<BlockPos> positions, @Nullable Object target) {
        return filterPositions(world, positions, categoryForTarget(target));
    }

    /** Fixed-category variant used by the concrete PortalMod/Glacier element mixins. */
    public static List<BlockPos> filterPositions(World world, List<BlockPos> positions, Category category) {
        List<BlockPos> filtered = new ArrayList<>();
        if (world == null || positions == null) return filtered;
        if (category == null) category = Category.OTHER;

        for (BlockPos indicatorPos : positions) {
            if (indicatorPos == null) continue;
            BlockState state = world.getBlockState(indicatorPos);

            if (state.getBlock() instanceof TestElementActivator) {
                // A disabled activator is absent, not an OFF input.
                if (TestElementDisableConfiguration.isDisabled(state)) continue;

                // A disallowed regular Indicator is likewise absent to this target.
                if (!allows(world, indicatorPos, category)) continue;
            }

            filtered.add(indicatorPos);
        }
        return filtered;
    }

    /** Fixed-category overload used by the concrete Allowed Outputs hooks. */
    public static IndicatorInfo checkPositions(World world, List<BlockPos> positions, Category category) {
        return IndicatorActivated.checkPositions(world, filterPositions(world, positions, category));
    }

    /** Glacier-owned target-classifying helper for callers that genuinely have an element instance rather than a preselected Category. */
    public static IndicatorInfo checkPositions(World world, List<BlockPos> positions, @Nullable Object target) {
        return IndicatorActivated.checkPositions(world, filterPositions(world, positions, target));
    }

    /** Build a full per-dimension sync snapshot for one joining/changing client. */
    public static CompoundNBT fullSync(ServerWorld world) {
        CompoundNBT sync = new CompoundNBT();
        sync.putBoolean("Replace", true);
        sync.put("Entries", writeEntries(data(world).copyMasks(), data(world).copyClipbrushToggleMasks(), data(world).copyClipbrushSubToggleMasks()));
        return sync;
    }

    /** Build one incremental mask update after the Hammer changes an indicator. */
    public static CompoundNBT singleSync(BlockPos pos, int mask) { return singleSync(pos, mask, 0, 0L); }

    public static CompoundNBT singleSync(BlockPos pos, int mask, int clipbrushToggleMask) { return singleSync(pos, mask, clipbrushToggleMask, 0L); }

    public static CompoundNBT singleSync(BlockPos pos, int mask, int clipbrushToggleMask, long clipbrushSubToggleMask) {
        CompoundNBT sync = new CompoundNBT();
        sync.putBoolean("Replace", false);
        Map<Long, Integer> one = new LinkedHashMap<>();
        one.put(pos.asLong(), sanitizeMask(mask));
        Map<Long, Integer> toggles = new LinkedHashMap<>();
        toggles.put(pos.asLong(), sanitizeClipbrushToggleMask(clipbrushToggleMask));
        Map<Long, Long> subToggles = new LinkedHashMap<>();
        subToggles.put(pos.asLong(), sanitizeClipbrushSubToggleMask(clipbrushSubToggleMask));
        sync.put("Entries", writeEntries(one, toggles, subToggles));
        return sync;
    }

    private static ListNBT writeEntries(Map<Long, Integer> entries, Map<Long, Integer> clipbrushToggles, Map<Long, Long> clipbrushSubToggles) {
        ListNBT list = new ListNBT();
        java.util.LinkedHashSet<Long> keys = new java.util.LinkedHashSet<>();
        keys.addAll(entries.keySet());
        keys.addAll(clipbrushToggles.keySet());
        keys.addAll(clipbrushSubToggles.keySet());
        for (Long key : keys) {
            CompoundNBT tag = new CompoundNBT();
            tag.putLong("Pos", key);
            tag.putInt("Mask", sanitizeMask(entries.getOrDefault(key, allMask())));
            tag.putInt("ClipbrushToggleMask", sanitizeClipbrushToggleMask(clipbrushToggles.getOrDefault(key, 0)));
            tag.putLong("ClipbrushSubToggleMask", sanitizeClipbrushSubToggleMask(clipbrushSubToggles.getOrDefault(key, 0L)));
            list.add(tag);
        }
        return list;
    }

    /** Called only from the client packet handler; no client classes are referenced here. */
    public static void applyClientSync(World world, CompoundNBT sync) {
        if (world == null || !world.isClientSide || sync == null) return;
        Map<Long, Integer> masks = CLIENT_MASKS.computeIfAbsent(world, ignored -> new LinkedHashMap<>());
        Map<Long, Integer> toggles = CLIENT_CLIPBRUSH_TOGGLES.computeIfAbsent(world, ignored -> new LinkedHashMap<>());
        Map<Long, Long> subToggles = CLIENT_CLIPBRUSH_SUB_TOGGLES.computeIfAbsent(world, ignored -> new LinkedHashMap<>());
        if (sync.getBoolean("Replace")) { masks.clear(); toggles.clear(); subToggles.clear(); }
        ListNBT list = sync.getList("Entries", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            long pos = entry.getLong("Pos");
            int mask = sanitizeMask(entry.getInt("Mask"));
            int toggleMask = sanitizeClipbrushToggleMask(entry.getInt("ClipbrushToggleMask"));
            long subToggleMask = sanitizeClipbrushSubToggleMask(entry.getLong("ClipbrushSubToggleMask"));
            if (mask == allMask()) masks.remove(pos); else masks.put(pos, mask);
            if (toggleMask == 0) toggles.remove(pos); else toggles.put(pos, toggleMask);
            if (subToggleMask == 0L) subToggles.remove(pos); else subToggles.put(pos, subToggleMask);
        }
        if (masks.isEmpty()) CLIENT_MASKS.remove(world);
        if (toggles.isEmpty()) CLIENT_CLIPBRUSH_TOGGLES.remove(world);
        if (subToggles.isEmpty()) CLIENT_CLIPBRUSH_SUB_TOGGLES.remove(world);
    }

    /** Maps native PortalMod/Glacier IndicatorActivated implementations onto GUI categories without changing those elements' own activation code. */
    public static Category categoryForTarget(@Nullable Object target) {
        if (target == null) return Category.OTHER;
        // callers that already resolved a Category must never be reclassified through the fallback target-name path.
        if (target instanceof Category) return (Category) target;
        String name = target.getClass().getName().toLowerCase(Locale.ROOT);

        // All Portal-style field emitters are grouped with fizzlers.
        if (name.contains("fizzler") || name.contains("fieldemitter")
                || name.contains("moralitysensor") || name.contains("mss.")
                || name.contains("copycubereset")) {
            return Category.FIZZLERS_FIELDS;
        }
        if (name.contains("chamberdoor")) return Category.DOORS;
        if (name.contains("laseremitter")) return Category.LASERS;
        if (name.contains("faithplate")) return Category.FAITH_PLATES;
        if (name.contains("cubedropper")) return Category.CUBE_DROPPERS;
        if (name.contains("autoportal")) return Category.AUTO_PORTALS;
        if (name.contains("clipbrush")) return Category.CLIPBRUSH_ZONES;
        if (name.contains("batterycharger")) return Category.BATTERY_CHARGERS;
        if (name.contains("antlinedecoder") || name.contains("antlineencoder")) return Category.ANTLINE_LOGIC;
        return Category.OTHER;
    }

    private static Data data(ServerWorld world) {
        return world.getDataStorage().computeIfAbsent(Data::new, DATA_NAME);
    }

    /** One saved-data instance per dimension. */
    private static final class Data extends WorldSavedData {
        private static final String ENTRIES_NBT = "Entries";
        private static final String POS_NBT = "Pos";
        private static final String MASK_NBT = "Mask";
        private static final String CLIPBRUSH_TOGGLE_NBT = "ClipbrushToggleMask";
        private static final String CLIPBRUSH_SUB_TOGGLE_NBT = "ClipbrushSubToggleMask";
        private final Map<Long, Integer> masks = new LinkedHashMap<>();
        private final Map<Long, Integer> clipbrushToggleMasks = new LinkedHashMap<>();
        private final Map<Long, Long> clipbrushSubToggleMasks = new LinkedHashMap<>();

        private Data() {
            super(DATA_NAME);
        }

        private int getMask(BlockPos pos) {
            return masks.getOrDefault(pos.asLong(), AntlineIndicatorOutputConfiguration.allMask());
        }

        private void setMask(BlockPos pos, int mask) {
            int clean = AntlineIndicatorOutputConfiguration.sanitizeMask(mask);
            long key = pos.asLong();
            if (clean == AntlineIndicatorOutputConfiguration.allMask()) {
                if (masks.remove(key) != null) setDirty();
                return;
            }
            Integer previous = masks.put(key, clean);
            if (previous == null || previous != clean) setDirty();
        }

        private int getClipbrushToggleMask(BlockPos pos) {
            return clipbrushToggleMasks.getOrDefault(pos.asLong(), 0);
        }

        private void setClipbrushToggleMask(BlockPos pos, int mask) {
            int clean = AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(mask);
            long key = pos.asLong();
            if (clean == 0) {
                if (clipbrushToggleMasks.remove(key) != null) setDirty();
                return;
            }
            Integer previous = clipbrushToggleMasks.put(key, clean);
            if (previous == null || previous != clean) setDirty();
        }

        private long getClipbrushSubToggleMask(BlockPos pos) {
            return clipbrushSubToggleMasks.getOrDefault(pos.asLong(), 0L);
        }

        private void setClipbrushSubToggleMask(BlockPos pos, long mask) {
            long clean = AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(mask);
            long key = pos.asLong();
            if (clean == 0L) {
                if (clipbrushSubToggleMasks.remove(key) != null) setDirty();
                return;
            }
            Long previous = clipbrushSubToggleMasks.put(key, clean);
            if (previous == null || previous.longValue() != clean) setDirty();
        }

        private void reset(BlockPos pos) {
            boolean dirty = masks.remove(pos.asLong()) != null;
            dirty |= clipbrushToggleMasks.remove(pos.asLong()) != null;
            dirty |= clipbrushSubToggleMasks.remove(pos.asLong()) != null;
            if (dirty) setDirty();
        }

        private Map<Long, Integer> copyMasks() { return new LinkedHashMap<>(masks); }
        private Map<Long, Integer> copyClipbrushToggleMasks() { return new LinkedHashMap<>(clipbrushToggleMasks); }
        private Map<Long, Long> copyClipbrushSubToggleMasks() { return new LinkedHashMap<>(clipbrushSubToggleMasks); }

        @Override
        public void load(CompoundNBT nbt) {
            masks.clear();
            clipbrushToggleMasks.clear();
            clipbrushSubToggleMasks.clear();
            ListNBT list = nbt.getList(ENTRIES_NBT, 10);
            for (int i = 0; i < list.size(); i++) {
                CompoundNBT entry = list.getCompound(i);
                long pos = entry.getLong(POS_NBT);
                int mask = AntlineIndicatorOutputConfiguration.sanitizeMask(entry.getInt(MASK_NBT));
                if (mask != AntlineIndicatorOutputConfiguration.allMask()) masks.put(pos, mask);
                int toggleMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(entry.getInt(CLIPBRUSH_TOGGLE_NBT));
                if (toggleMask != 0) clipbrushToggleMasks.put(pos, toggleMask);
                long subToggleMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(entry.getLong(CLIPBRUSH_SUB_TOGGLE_NBT));
                if (subToggleMask != 0L) clipbrushSubToggleMasks.put(pos, subToggleMask);
            }
        }

        @Override
        public CompoundNBT save(CompoundNBT nbt) {
            ListNBT list = new ListNBT();
            java.util.LinkedHashSet<Long> keys = new java.util.LinkedHashSet<>();
            keys.addAll(masks.keySet());
            keys.addAll(clipbrushToggleMasks.keySet());
            keys.addAll(clipbrushSubToggleMasks.keySet());
            for (Long key : keys) {
                CompoundNBT saved = new CompoundNBT();
                saved.putLong(POS_NBT, key);
                saved.putInt(MASK_NBT, masks.getOrDefault(key, AntlineIndicatorOutputConfiguration.allMask()));
                saved.putInt(CLIPBRUSH_TOGGLE_NBT, clipbrushToggleMasks.getOrDefault(key, 0));
                saved.putLong(CLIPBRUSH_SUB_TOGGLE_NBT, clipbrushSubToggleMasks.getOrDefault(key, 0L));
                list.add(saved);
            }
            nbt.put(ENTRIES_NBT, list);
            return nbt;
        }
    }
}
