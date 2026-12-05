package net.glacier.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.SchrodingersCube;
import net.portalmod.common.sorted.cube.glacier.SpaceCube;
import net.portalmod.common.sorted.cubedropper.CubeDropperBlock;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Server-side configuration bridge for a Cube Dropper's stored entity template. */
public final class CubeDropperConfiguration {
    private static final ResourceLocation APERTUREPROPS_REDIRECTION_CUBE =
            new ResourceLocation("apertureprops", "redirection_cube");
    public static final String OUTPUT_COUNT_NBT = "GlacierDropperOutputCount";
    public static final String RESPAWN_INDIVIDUALLY_NBT = "GlacierDropperRespawnIndividually";
    /** Ordered entity ids used by Hammer -> Cube Selection. */
    public static final String CUBE_SELECTION_NBT = "GlacierDropperCubeSelection";
    /** Per-selection requested quantities. */
    public static final String CUBE_QUANTITIES_NBT = "GlacierDropperCubeQuantities";
    /** Per-selected-slot Hammer data (timer/channel). */
    public static final String CUBE_OPTIONS_NBT = "GlacierDropperCubeOptions";
    public static final String OPTION_ENTITY_ID_NBT = "EntityId";
    /** Zero-based drop-order slot stored on Hammer and Ice Pick option records. */
    public static final String SELECTION_SLOT_NBT = "SelectionSlot";
    /** Per-selected-slot Ice Pick profiles. */
    public static final String CUBE_ICE_PICK_OPTIONS_NBT = "GlacierDropperIcePickOptions";
    public static final String ICE_PICK_ENTITY_ID_NBT = "EntityTypeId";
    public static final String MULTI_ICE_PICK_NBT = "GlacierDropperMultiIcePick";
    public static final int MAX_SELECTED_CUBES = 5;
    public static final String TARGET_DROPPER_NBT = "Dropper";
    public static final String TARGET_POS_NBT = "DropperPos";
    /** Maximum count selectable through the Hammer GUI. */
    public static final int GUI_MAX_OUTPUT_COUNT = 20;
    private static final String CLIPBOARD_HAS_ENTITY_NBT = "HasEntity";
    private static final String CLIPBOARD_ENTITY_NBT = "Entity";
    private static final String CLIPBOARD_DISABLED_NBT = "Disabled";
    private static final String CLIPBOARD_VISUALLY_DISABLED_NBT = "VisuallyDisabled";

    private CubeDropperConfiguration() {
    }

    public static boolean isHammerConfigurableOption(CompoundNBT option) {
        return option != null && (option.getBoolean("Timed") || option.getBoolean("ChannelCapable"));
    }

    /** Captures the complete persistent Cube Dropper configuration without runtime deployment state. */
    public static CompoundNBT copyConfiguration(CubeDropperTileEntity dropper) {
        CompoundNBT clipboard = new CompoundNBT();
        if (dropper == null) return clipboard;

        boolean hasEntity = dropper.entityNBT != null;
        clipboard.putBoolean(CLIPBOARD_HAS_ENTITY_NBT, hasEntity);
        if (hasEntity) {
            CompoundNBT template = dropper.entityNBT.copy();
            stripSpawnIdentity(template);
            clipboard.put(CLIPBOARD_ENTITY_NBT, template);
        }
        clipboard.putBoolean(CLIPBOARD_DISABLED_NBT,
                TestElementDisableConfiguration.manualFunctionallyDisabled(dropper.getLevel(), dropper.getBlockPos()));
        clipboard.putBoolean(CLIPBOARD_VISUALLY_DISABLED_NBT,
                TestElementDisableConfiguration.manualVisuallyDisabled(dropper.getLevel(), dropper.getBlockPos()));
        return clipboard;
    }

    /** Replaces a Cube Dropper's persistent configuration while resetting only runtime deployment state. */
    public static boolean pasteConfiguration(CubeDropperTileEntity dropper, CompoundNBT clipboard) {
        if (dropper == null || clipboard == null || !clipboard.contains(CLIPBOARD_HAS_ENTITY_NBT, 1)) return false;

        // A configuration replacement invalidates the old released/reserve batch and also resets
        // CubeDropperMultiOutputMixin's transient deployment cursor through its removeAllEntities hook.
        dropper.removeAllEntities();
        dropper.openTicks = 0;
        dropper.wasActive = false;

        World level = dropper.getLevel();
        BlockState state = dropper.getBlockState();
        if (level != null && state.getBlock() instanceof CubeDropperBlock
                && state.hasProperty(CubeDropperBlock.OPEN) && state.getValue(CubeDropperBlock.OPEN)) {
            ((CubeDropperBlock)state.getBlock()).setOpen(false, state, level, dropper.getBlockPos());
        }

        if (clipboard.getBoolean(CLIPBOARD_HAS_ENTITY_NBT) && clipboard.contains(CLIPBOARD_ENTITY_NBT, 10)) {
            CompoundNBT template = clipboard.getCompound(CLIPBOARD_ENTITY_NBT).copy();
            stripSpawnIdentity(template);
            dropper.entityNBT = template;
        } else {
            dropper.entityNBT = null;
        }
        dropper.setChanged();

        if (level instanceof ServerWorld) {
            CompoundNBT disabled = new CompoundNBT();
            disabled.putBoolean(TestElementDisableConfiguration.TARGET_TEST_ELEMENT_NBT, true);
            disabled.putLong(TestElementDisableConfiguration.TARGET_POS_NBT, dropper.getBlockPos().asLong());
            disabled.putBoolean(TestElementDisableConfiguration.DISABLED_NBT,
                    clipboard.getBoolean(CLIPBOARD_DISABLED_NBT));
            disabled.putBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT,
                    clipboard.contains(CLIPBOARD_VISUALLY_DISABLED_NBT, 1)
                            ? clipboard.getBoolean(CLIPBOARD_VISUALLY_DISABLED_NBT)
                            : clipboard.getBoolean(CLIPBOARD_DISABLED_NBT));
            TestElementDisableConfiguration.apply(level, disabled);
        }
        return true;
    }

    @Nullable
    public static CompoundNBT snapshot(CubeDropperTileEntity dropper) {
        if (dropper == null) return null;
        Entity template = loadTemplate(dropper);
        if (template != null && !IcePickConfig.isSupported(template)) return null;

        // Empty droppers still return a Hammer payload so Cube Selection can seed them.
        CompoundNBT data = template == null ? new CompoundNBT() : IcePickConfig.snapshot(template);
        data.putBoolean(TARGET_DROPPER_NBT, true);
        data.putLong(TARGET_POS_NBT, dropper.getBlockPos().asLong());
        data.putInt("DropCount", getOutputCount(dropper));
        data.putBoolean("RespawnIndividually", respawnsIndividually(dropper));
        List<String> selected = getSelectedCubeIds(dropper);
        writeSelectionList(data, selected);
        writeSelectionCounts(data, readSelectionCounts(dropper.entityNBT, selected.size()), selected.size());
        // DropCount remains a mirrored compatibility field; quantities are main once present.
        data.putInt("DropCount", selectionCountTotal(readSelectionCounts(data, selected.size())));
        writeCubeOptions(data, snapshotCubeOptions(dropper, selected));
        if (selected.size() > 1) {
            writeIcePickOptions(data, snapshotIcePickOptions(dropper, selected));
            data.putBoolean(MULTI_ICE_PICK_NBT, true);
        }
        projectSingleConfigurableOptionToLegacyFields(data);
        TestElementDisableConfiguration.mergeSnapshot(data, dropper.getLevel(), dropper.getBlockPos());
        return data;
    }

    /** Returns the configured ordered selection, or the original PortalMod template id for legacy droppers. */
    public static List<String> getSelectedCubeIds(CubeDropperTileEntity dropper) {
        if (dropper == null || dropper.entityNBT == null) return new ArrayList<>();
        List<String> selected = readSelectionList(dropper.entityNBT);
        if (!selected.isEmpty()) return selected;
        String legacyId = dropper.entityNBT.getString("id").trim();
        if (!legacyId.isEmpty()) selected.add(legacyId);
        return selected;
    }


    /** Reads the ordered per-slot configurable payload used by the Hammer Cube Options submenu. */
    public static List<CompoundNBT> readCubeOptions(CompoundNBT source) {
        List<CompoundNBT> result = new ArrayList<>();
        if (source == null || !source.contains(CUBE_OPTIONS_NBT, 9)) return result;
        net.minecraft.nbt.ListNBT list = source.getList(CUBE_OPTIONS_NBT, 10);
        for (int i = 0; i < list.size() && result.size() < MAX_SELECTED_CUBES; i++) {
            CompoundNBT option = list.getCompound(i).copy();
            String id = option.getString(OPTION_ENTITY_ID_NBT).trim();
            if (id.isEmpty()) continue;
            try { new ResourceLocation(id); } catch (RuntimeException ignored) { continue; }
            option.putString(OPTION_ENTITY_ID_NBT, id);
            if (option.contains(SELECTION_SLOT_NBT)) {
                int slot = option.getInt(SELECTION_SLOT_NBT);
                if (slot < 0 || slot >= MAX_SELECTED_CUBES) option.remove(SELECTION_SLOT_NBT);
                else option.putInt(SELECTION_SLOT_NBT, slot);
            }
            option.putString("Channel", IcePickConfig.sanitizeChannel(option.getString("Channel")));
            if (option.getBoolean("Timed")) {
                option.putInt("TimeSeconds", Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                        option.contains("TimeSeconds") ? option.getInt("TimeSeconds") : 1)));
            }
            if (option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
                option.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, RedirectionCubeConfig.clampLaserDistance(
                        option.contains(RedirectionCubeConfig.RANGE_VALUE_NBT, 99)
                                ? option.getInt(RedirectionCubeConfig.RANGE_VALUE_NBT)
                                : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE));
            }
            if (option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
                option.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, RedirectionCubeConfig.clampBendDistance(
                        option.contains(RedirectionCubeConfig.BEND_VALUE_NBT, 99)
                                ? option.getDouble(RedirectionCubeConfig.BEND_VALUE_NBT)
                                : RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE));
            }
            result.add(option);
        }
        return result;
    }

    public static void writeCubeOptions(CompoundNBT target, List<CompoundNBT> options) {
        if (target == null) return;
        net.minecraft.nbt.ListNBT list = new net.minecraft.nbt.ListNBT();
        if (options != null) {
            for (CompoundNBT raw : options) {
                if (list.size() >= MAX_SELECTED_CUBES || raw == null) break;
                String id = raw.getString(OPTION_ENTITY_ID_NBT).trim();
                if (id.isEmpty()) continue;
                CompoundNBT option = raw.copy();
                option.putString(OPTION_ENTITY_ID_NBT, id);
                if (option.contains(SELECTION_SLOT_NBT)) {
                    int slot = option.getInt(SELECTION_SLOT_NBT);
                    if (slot < 0 || slot >= MAX_SELECTED_CUBES) option.remove(SELECTION_SLOT_NBT);
                    else option.putInt(SELECTION_SLOT_NBT, slot);
                }
                option.putString("Channel", IcePickConfig.sanitizeChannel(option.getString("Channel")));
                if (option.getBoolean("Timed")) {
                    option.putInt("TimeSeconds", Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                            option.contains("TimeSeconds") ? option.getInt("TimeSeconds") : 1)));
                }
                if (option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
                    option.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, RedirectionCubeConfig.clampLaserDistance(
                            option.contains(RedirectionCubeConfig.RANGE_VALUE_NBT, 99)
                                    ? option.getInt(RedirectionCubeConfig.RANGE_VALUE_NBT)
                                    : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE));
                }
                if (option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
                    option.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, RedirectionCubeConfig.clampBendDistance(
                            option.contains(RedirectionCubeConfig.BEND_VALUE_NBT, 99)
                                    ? option.getDouble(RedirectionCubeConfig.BEND_VALUE_NBT)
                                    : RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE));
                }
                list.add(option);
            }
        }
        target.put(CUBE_OPTIONS_NBT, list);
    }

    @Nullable
    public static CompoundNBT findCubeOption(CompoundNBT source, String entityId) {
        if (entityId == null || entityId.trim().isEmpty()) return null;
        for (CompoundNBT option : readCubeOptions(source)) {
            if (entityId.equals(option.getString(OPTION_ENTITY_ID_NBT))) return option;
        }
        return null;
    }

    /** Resolves a Hammer option by exact drop slot, with unindexed /data as fallback. */
    @Nullable
    public static CompoundNBT findCubeOption(CompoundNBT source, int selectionSlot, String entityId) {
        if (entityId == null || entityId.trim().isEmpty()) return null;
        CompoundNBT legacy = null;
        for (CompoundNBT option : readCubeOptions(source)) {
            if (!entityId.equals(option.getString(OPTION_ENTITY_ID_NBT))) continue;
            if (option.contains(SELECTION_SLOT_NBT) && option.getInt(SELECTION_SLOT_NBT) == selectionSlot) return option;
            if (!option.contains(SELECTION_SLOT_NBT) && legacy == null) legacy = option;
        }
        return legacy;
    }

    public static int countConfigurableCubeOptions(CompoundNBT source) {
        int count = 0;
        for (CompoundNBT option : readCubeOptions(source)) {
            if (isHammerConfigurableOption(option)) count++;
        }
        return count;
    }

    /** Creates a default option snapshot for a newly selected cube before the main Hammer menu is saved. */
    @Nullable
    public static CompoundNBT createOptionSnapshot(World level, String entityId) {
        return createOptionSnapshot(level, entityId, -1);
    }

    @Nullable
    public static CompoundNBT createOptionSnapshot(World level, String entityId, int selectionSlot) {
        if (level == null || entityId == null || entityId.trim().isEmpty()) return null;
        ResourceLocation id;
        try { id = new ResourceLocation(entityId.trim()); } catch (RuntimeException ignored) { return null; }
        EntityType<?> type = ForgeRegistries.ENTITIES.getValue(id);
        if (type == null) return null;
        Entity entity;
        try { entity = type.create(level); } catch (RuntimeException ignored) { return null; }
        if (entity == null) return null;
        return snapshotOption(entityId.trim(), entity, selectionSlot);
    }

    /** Ensures one independent Hammer option record exists for every configurable selected slot. */
    public static void ensureCubeOptionsForSelection(World level, CompoundNBT data) {
        // Projects dropper per-selection options back into the legacy ChannelCapable/Timed fields.
        if (data == null || !data.getBoolean(TARGET_DROPPER_NBT)) return;
        List<String> selected = readSelectionList(data);
        List<CompoundNBT> existing = readCubeOptions(data);
        boolean[] used = new boolean[existing.size()];
        List<CompoundNBT> ordered = new ArrayList<>();
        for (int slot = 0; slot < selected.size(); slot++) {
            String id = selected.get(slot);
            int matchIndex = -1;
            for (int i = 0; i < existing.size(); i++) {
                CompoundNBT option = existing.get(i);
                if (!used[i] && id.equals(option.getString(OPTION_ENTITY_ID_NBT))
                        && option.contains(SELECTION_SLOT_NBT)
                        && option.getInt(SELECTION_SLOT_NBT) == slot) {
                    matchIndex = i;
                    break;
                }
            }
            if (matchIndex < 0) {
                for (int i = 0; i < existing.size(); i++) {
                    CompoundNBT option = existing.get(i);
                    if (!used[i] && id.equals(option.getString(OPTION_ENTITY_ID_NBT))
                            && !option.contains(SELECTION_SLOT_NBT)) {
                        matchIndex = i;
                        break;
                    }
                }
            }
            if (matchIndex < 0) {
                // Reordering/inserting a slot should carry the old cube's settings with that occurrence when possible, even if its previous numeric slot changed.
                for (int i = 0; i < existing.size(); i++) {
                    CompoundNBT option = existing.get(i);
                    if (!used[i] && id.equals(option.getString(OPTION_ENTITY_ID_NBT))
                            && !optionReservedForOwnSlot(option, selected, OPTION_ENTITY_ID_NBT, slot)) {
                        matchIndex = i;
                        break;
                    }
                }
            }

            CompoundNBT match = null;
            if (matchIndex >= 0) {
                used[matchIndex] = true;
                match = existing.get(matchIndex).copy();
            }
            if (match == null) match = createOptionSnapshot(level, id, slot);
            if (match != null && isHammerConfigurableOption(match)) {
                match.putString(OPTION_ENTITY_ID_NBT, id);
                match.putInt(SELECTION_SLOT_NBT, slot);
                ordered.add(match);
            }
        }
        writeCubeOptions(data, ordered);
        projectSingleConfigurableOptionToLegacyFields(data);
    }

    private static CompoundNBT snapshotOption(String entityId, Entity entity) {
        return snapshotOption(entityId, entity, -1);
    }

    private static CompoundNBT snapshotOption(String entityId, Entity entity, int selectionSlot) {
        CompoundNBT option = new CompoundNBT();
        option.putString(OPTION_ENTITY_ID_NBT, entityId);
        if (selectionSlot >= 0) option.putInt(SELECTION_SLOT_NBT, selectionSlot);
        boolean channelCapable = IcePickConfig.isChannelCapable(entity);
        option.putBoolean("ChannelCapable", channelCapable);
        if (channelCapable) option.putString("Channel", IcePickConfig.getChannel(entity));
        CubeTimerConfig.addSnapshot(entity, option);
        return option;
    }

    private static List<CompoundNBT> snapshotCubeOptions(CubeDropperTileEntity dropper, List<String> selected) {
        List<CompoundNBT> result = new ArrayList<>();
        if (dropper == null || dropper.getLevel() == null || selected == null) return result;
        for (int i = 0; i < selected.size(); i++) {
            String id = selected.get(i);
            CompoundNBT spawn = dropper.entityNBT == null ? null : buildSelectionSpawnTemplate(dropper.entityNBT, i);
            Entity entity = spawn == null ? null : EntityType.loadEntityRecursive(spawn, dropper.getLevel(), e -> e);
            if (entity == null) {
                CompoundNBT fallback = createOptionSnapshot(dropper.getLevel(), id, i);
                if (fallback != null && isHammerConfigurableOption(fallback)) result.add(fallback);
                continue;
            }
            CompoundNBT option = snapshotOption(id, entity, i);
            if (isHammerConfigurableOption(option)) result.add(option);
        }
        return result;
    }

    /** Keeps the old one-cube Hammer fields working while multi-option droppers use the submenu. */
    public static void projectSingleConfigurableOptionToLegacyFields(CompoundNBT data) {
        if (data == null) return;
        List<CompoundNBT> configurable = new ArrayList<>();
        for (CompoundNBT option : readCubeOptions(data)) {
            if (isHammerConfigurableOption(option)) configurable.add(option);
        }
        if (configurable.size() != 1) {
            data.putBoolean("ChannelCapable", false);
            data.putBoolean("Timed", false);
            data.putBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT, false);
            data.putBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT, false);
            return;
        }
        CompoundNBT option = configurable.get(0);
        boolean channel = option.getBoolean("ChannelCapable");
        boolean timed = option.getBoolean("Timed");
        data.putBoolean("ChannelCapable", channel);
        data.putBoolean("Timed", timed);
        data.putBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT, option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT));
        data.putBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT, option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT));
        if (option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
            data.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, option.getInt(RedirectionCubeConfig.RANGE_VALUE_NBT));
        }
        if (option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
            data.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, option.getDouble(RedirectionCubeConfig.BEND_VALUE_NBT));
        }
        if (channel) data.putString("Channel", option.getString("Channel"));
        if (timed) {
            data.putBoolean("Permanent", option.getBoolean("Permanent"));
            data.putInt("TimeSeconds", Math.max(1, option.getInt("TimeSeconds")));
        }
    }

    /** Reads ordered per-slot Ice Pick profiles used by multi-selection droppers. */
    public static List<CompoundNBT> readIcePickOptions(CompoundNBT source) {
        List<CompoundNBT> result = new ArrayList<>();
        if (source == null || !source.contains(CUBE_ICE_PICK_OPTIONS_NBT, 9)) return result;
        net.minecraft.nbt.ListNBT list = source.getList(CUBE_ICE_PICK_OPTIONS_NBT, 10);
        for (int i = 0; i < list.size() && result.size() < MAX_SELECTED_CUBES; i++) {
            CompoundNBT option = list.getCompound(i).copy();
            String id = option.getString(ICE_PICK_ENTITY_ID_NBT).trim();
            if (id.isEmpty()) continue;
            try { new ResourceLocation(id); } catch (RuntimeException ignored) { continue; }
            option.putString(ICE_PICK_ENTITY_ID_NBT, id);
            if (option.contains(SELECTION_SLOT_NBT)) {
                int slot = option.getInt(SELECTION_SLOT_NBT);
                if (slot < 0 || slot >= MAX_SELECTED_CUBES) option.remove(SELECTION_SLOT_NBT);
                else option.putInt(SELECTION_SLOT_NBT, slot);
            }
            result.add(option);
        }
        return result;
    }

    public static void writeIcePickOptions(CompoundNBT target, List<CompoundNBT> options) {
        if (target == null) return;
        net.minecraft.nbt.ListNBT list = new net.minecraft.nbt.ListNBT();
        if (options != null) {
            for (CompoundNBT raw : options) {
                if (list.size() >= MAX_SELECTED_CUBES || raw == null) break;
                String id = raw.getString(ICE_PICK_ENTITY_ID_NBT).trim();
                if (id.isEmpty()) continue;
                CompoundNBT option = raw.copy();
                option.putString(ICE_PICK_ENTITY_ID_NBT, id);
                if (option.contains(SELECTION_SLOT_NBT)) {
                    int slot = option.getInt(SELECTION_SLOT_NBT);
                    if (slot < 0 || slot >= MAX_SELECTED_CUBES) option.remove(SELECTION_SLOT_NBT);
                    else option.putInt(SELECTION_SLOT_NBT, slot);
                }
                // GUI/network-only routing fields must never become part of the stored profile.
                option.remove(TARGET_DROPPER_NBT);
                option.remove(TARGET_POS_NBT);
                option.remove(MULTI_ICE_PICK_NBT);
                list.add(option);
            }
        }
        target.put(CUBE_ICE_PICK_OPTIONS_NBT, list);
    }

    @Nullable
    public static CompoundNBT findIcePickOption(CompoundNBT source, String entityId) {
        if (entityId == null || entityId.trim().isEmpty()) return null;
        for (CompoundNBT option : readIcePickOptions(source)) {
            if (entityId.equals(option.getString(ICE_PICK_ENTITY_ID_NBT))) return option;
        }
        return null;
    }

    /** Resolves an Ice Pick profile by exact drop slot, with unindexed data as fallback. */
    @Nullable
    public static CompoundNBT findIcePickOption(CompoundNBT source, int selectionSlot, String entityId) {
        if (entityId == null || entityId.trim().isEmpty()) return null;
        CompoundNBT legacy = null;
        for (CompoundNBT option : readIcePickOptions(source)) {
            if (!entityId.equals(option.getString(ICE_PICK_ENTITY_ID_NBT))) continue;
            if (option.contains(SELECTION_SLOT_NBT) && option.getInt(SELECTION_SLOT_NBT) == selectionSlot) return option;
            if (!option.contains(SELECTION_SLOT_NBT) && legacy == null) legacy = option;
        }
        return legacy;
    }

    @Nullable
    public static CompoundNBT createIcePickSnapshot(World level, String entityId) {
        return createIcePickSnapshot(level, entityId, -1);
    }

    @Nullable
    public static CompoundNBT createIcePickSnapshot(World level, String entityId, int selectionSlot) {
        if (level == null || entityId == null || entityId.trim().isEmpty()) return null;
        ResourceLocation id;
        try { id = new ResourceLocation(entityId.trim()); } catch (RuntimeException ignored) { return null; }
        EntityType<?> type = ForgeRegistries.ENTITIES.getValue(id);
        if (type == null) return null;
        Entity entity;
        try { entity = type.create(level); } catch (RuntimeException ignored) { return null; }
        if (!IcePickConfig.isSupported(entity)) return null;
        CompoundNBT snapshot = IcePickConfig.snapshot(entity);
        snapshot.putString(ICE_PICK_ENTITY_ID_NBT, id.toString());
        if (selectionSlot >= 0) snapshot.putInt(SELECTION_SLOT_NBT, selectionSlot);
        return snapshot;
    }

    private static List<CompoundNBT> snapshotIcePickOptions(CubeDropperTileEntity dropper, List<String> selected) {
        List<CompoundNBT> result = new ArrayList<>();
        if (dropper == null || dropper.getLevel() == null || selected == null) return result;
        for (int i = 0; i < selected.size(); i++) {
            String id = selected.get(i);
            CompoundNBT spawn = dropper.entityNBT == null ? null
                    : buildSelectionSpawnTemplate(dropper.entityNBT, i);
            Entity entity = spawn == null ? null
                    : EntityType.loadEntityRecursive(spawn, dropper.getLevel(), e -> e);
            CompoundNBT snapshot = entity != null && IcePickConfig.isSupported(entity)
                    ? IcePickConfig.snapshot(entity) : createIcePickSnapshot(dropper.getLevel(), id, i);
            if (snapshot == null) continue;
            snapshot.putString(ICE_PICK_ENTITY_ID_NBT, id);
            snapshot.putInt(SELECTION_SLOT_NBT, i);
            result.add(snapshot);
        }
        return result;
    }

    /** Reads a selection payload from either a GUI packet or the stored dropper template. */
    public static List<String> readSelectionList(CompoundNBT source) {
        List<String> result = new ArrayList<>();
        if (source == null || !source.contains(CUBE_SELECTION_NBT, 9)) return result;
        net.minecraft.nbt.ListNBT list = source.getList(CUBE_SELECTION_NBT, 8);
        for (int i = 0; i < list.size() && result.size() < MAX_SELECTED_CUBES; i++) {
            String id = list.getString(i).trim();
            if (id.isEmpty()) continue;
            try {
                new ResourceLocation(id);
                result.add(id);
            } catch (RuntimeException ignored) {
            }
        }
        return result;
    }

    public static void writeSelectionList(CompoundNBT target, List<String> selected) {
        if (target == null) return;
        net.minecraft.nbt.ListNBT list = new net.minecraft.nbt.ListNBT();
        if (selected != null) {
            for (String id : selected) {
                if (list.size() >= MAX_SELECTED_CUBES || id == null || id.trim().isEmpty()) break;
                list.add(net.minecraft.nbt.StringNBT.valueOf(id.trim()));
            }
        }
        target.put(CUBE_SELECTION_NBT, list);
    }

    /** Reads per-selection quantities. */
    public static List<Integer> readSelectionCounts(CompoundNBT source, int selectionSize) {
        List<Integer> result = new ArrayList<>();
        int size = Math.max(0, Math.min(MAX_SELECTED_CUBES, selectionSize));
        if (size <= 0) return result;

        if (source != null && source.contains(CUBE_QUANTITIES_NBT, 9)) {
            net.minecraft.nbt.ListNBT list = source.getList(CUBE_QUANTITIES_NBT, 3);
            if (!list.isEmpty()) {
                for (int i = 0; i < size; i++) {
                    int value = i < list.size() ? list.getInt(i) : 1;
                    result.add(Math.max(1, value));
                }

                /*
                 * Single-type droppers historically also stored a mirrored total-count field.
                 * A few edit/migration paths could leave the per-selection quantity at 1 while
                 * the mirrored total correctly remained 2+, which made WAIT mode issue only the
                 * one native stocked cube.  With one selected type there is no ambiguity: any
                 * larger mirrored total is necessarily additional copies of that same type.
                 */
                if (size == 1 && source != null) {
                    int mirrored = 0;
                    if (source.contains("DropCount", 99)) mirrored = Math.max(mirrored, source.getInt("DropCount"));
                    if (source.contains(OUTPUT_COUNT_NBT, 99)) mirrored = Math.max(mirrored, source.getInt(OUTPUT_COUNT_NBT));
                    if (mirrored > result.get(0)) result.set(0, Math.max(1, mirrored));
                }
                return result;
            }
        }

        int total = size;
        if (source != null) {
            if (source.contains("DropCount", 99)) total = Math.max(size, source.getInt("DropCount"));
            else if (source.contains(OUTPUT_COUNT_NBT, 99)) total = Math.max(size, source.getInt(OUTPUT_COUNT_NBT));
        }
        int base = Math.max(1, total / size);
        int remainder = Math.max(0, total - base * size);
        for (int i = 0; i < size; i++) result.add(base + (i < remainder ? 1 : 0));
        return result;
    }

    public static void writeSelectionCounts(CompoundNBT target, List<Integer> counts, int selectionSize) {
        if (target == null) return;
        int size = Math.max(0, Math.min(MAX_SELECTED_CUBES, selectionSize));
        net.minecraft.nbt.ListNBT list = new net.minecraft.nbt.ListNBT();
        for (int i = 0; i < size; i++) {
            int value = counts != null && i < counts.size() ? counts.get(i) : 1;
            list.add(net.minecraft.nbt.IntNBT.valueOf(Math.max(1, value)));
        }
        target.put(CUBE_QUANTITIES_NBT, list);
    }

    public static int selectionCountTotal(List<Integer> counts) {
        long total = 0L;
        if (counts != null) {
            for (Integer value : counts) total += Math.max(1, value == null ? 1 : value);
        }
        if (total <= 0L) return 0;
        return (int)Math.min(Integer.MAX_VALUE, total);
    }

    public static int desiredCountForSelectionSlot(CompoundNBT source, int selectionSlot) {
        List<String> selected = readSelectionList(source);
        if (selected.isEmpty() || selectionSlot < 0 || selectionSlot >= selected.size()) return 0;
        List<Integer> counts = readSelectionCounts(source, selected.size());
        return selectionSlot < counts.size() ? Math.max(1, counts.get(selectionSlot)) : 1;
    }

    /** Resolves an output ordinal to a selected Cube slot while respecting per-slot quantities. */
    public static int selectionSlotForOutputIndex(CompoundNBT source, int outputIndex) {
        List<String> selected = readSelectionList(source);
        if (selected.isEmpty()) return 0;
        List<Integer> counts = readSelectionCounts(source, selected.size());
        int total = selectionCountTotal(counts);
        if (total <= 0) return 0;

        long target = Math.floorMod(outputIndex, total);
        long emitted = 0L;
        for (int slot = 0; slot < counts.size(); slot++) {
            long count = Math.max(1, counts.get(slot));
            long endExclusive = emitted + count;
            if (target < endExclusive) return slot;
            emitted = endExclusive;
        }
        return Math.max(0, counts.size() - 1);
    }

    /**
     * Returns the configured Cube Selection slot that is currently under its live quota.
     * This is shared with optional transport integrations (for example PMM vacuum tubes),
     * so they can preserve Glacier's mixed-type/quantity script instead of treating the
     * dropper as one anonymous cube.
     */
    public static int findMissingSelectionSlot(CubeDropperTileEntity dropper) {
        if (dropper == null || dropper.entityNBT == null || !(dropper.getLevel() instanceof ServerWorld)) return -1;
        List<String> selected = readSelectionList(dropper.entityNBT);
        int selectionSize = Math.max(1, selected.size());
        int desired = getOutputCount(dropper);
        int[] expected = new int[selectionSize];
        int[] liveBySlot = new int[selectionSize];

        if (selected.isEmpty()) {
            expected[0] = desired;
        } else {
            List<Integer> configured = readSelectionCounts(dropper.entityNBT, selected.size());
            for (int slot = 0; slot < selectionSize; slot++) {
                expected[slot] = slot < configured.size() ? Math.max(1, configured.get(slot)) : 1;
            }
        }

        ServerWorld server = (ServerWorld)dropper.getLevel();
        if (dropper.entityUUIDs != null) {
            for (int tracked = 0; tracked < dropper.entityUUIDs.size(); tracked++) {
                UUID uuid = dropper.entityUUIDs.get(tracked);
                Entity entity = uuid == null ? null : server.getEntity(uuid);
                if (entity == null || !entity.isAlive()) continue;
                int slot = 0;
                if (selectionSize > 1) {
                    CompoundNBT persistent = entity.getPersistentData();
                    if (persistent.contains("GlacierDropperSelectionSlot", 3)) {
                        slot = Math.floorMod(persistent.getInt("GlacierDropperSelectionSlot"), selectionSize);
                    } else {
                        slot = selectionSlotForOutputIndex(dropper.entityNBT, tracked);
                    }
                }
                liveBySlot[slot]++;
            }
        }

        for (int output = 0; output < desired; output++) {
            int slot = selected.isEmpty() ? 0 : selectionSlotForOutputIndex(dropper.entityNBT, output);
            if (liveBySlot[slot] < expected[slot]) return slot;
        }
        return -1;
    }

    /** Template used for the next native PortalMod addEntity call. */
    public static CompoundNBT buildSelectionSpawnTemplate(CompoundNBT rootTemplate, int selectionIndex) {
        if (rootTemplate == null) return null;
        List<String> selected = readSelectionList(rootTemplate);
        if (selected.isEmpty()) {
            CompoundNBT legacy = rootTemplate.copy();
            stripSpawnIdentity(legacy);
            return legacy;
        }

        int index = Math.floorMod(selectionIndex, selected.size());
        CompoundNBT spawn;
        if (index == 0 && selected.get(0).equals(rootTemplate.getString("id"))) {
            spawn = rootTemplate.copy();
        } else {
            spawn = new CompoundNBT();
            spawn.putString("id", selected.get(index));
        }
        CompoundNBT icePickOption = findIcePickOption(rootTemplate, index, selected.get(index));
        if (icePickOption != null) IcePickConfig.writeDropperSnapshotToEntityNbt(spawn, icePickOption);
        CompoundNBT option = findCubeOption(rootTemplate, index, selected.get(index));
        if (option != null) applyOptionToSpawnNbt(spawn, option);
        stripSpawnIdentity(spawn);
        return spawn;
    }

    private static void applyOptionToSpawnNbt(CompoundNBT spawn, CompoundNBT option) {
        if (spawn == null || option == null) return;
        String id = option.getString(OPTION_ENTITY_ID_NBT);
        ResourceLocation key;
        try { key = new ResourceLocation(id); } catch (RuntimeException ignored) { return; }
        String path = key.getPath();
        if (option.getBoolean("Timed")) {
            int ticks = option.getBoolean("Permanent") ? 0
                    : Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS, option.getInt("TimeSeconds"))) * 20;
            if ("copy_cube".equals(path) || "klek_cube".equals(path)) {
                spawn.putInt("GlacierCopyCubeCopyDuration", ticks);
                spawn.putInt("GlacierCopyCubeRemainingTicks", 0);
            } else if ("battery_cube".equals(path)) {
                spawn.putInt("GlacierBatteryCubeTotalTicks", ticks);
                spawn.putInt("GlacierBatteryCubeRemainingTicks", ticks);
            }
        }
        if (option.getBoolean("ChannelCapable") && "schrodingers_cube".equals(path)) {
            String channel = IcePickConfig.sanitizeChannel(option.getString("Channel"));
            spawn.remove(SchrodingersCube.CHANNEL_NBT);
            spawn.remove(SchrodingersCube.LINK_ORDER_NBT);
            if (channel.isEmpty()) spawn.remove(SchrodingersCube.PENDING_DROPPER_CHANNEL_NBT);
            else spawn.putString(SchrodingersCube.PENDING_DROPPER_CHANNEL_NBT, channel);
        }
        RedirectionCubeConfig.writeSnapshotToEntityNbt(spawn, option);
    }

    @Nullable
    public static Entity loadTemplate(CubeDropperTileEntity dropper) {
        if (dropper == null || dropper.getLevel() == null || dropper.entityNBT == null) return null;
        return EntityType.loadEntityRecursive(dropper.entityNBT.copy(), dropper.getLevel(), entity -> entity);
    }

    public static int getOutputCount(CubeDropperTileEntity dropper) {
        if (dropper == null || dropper.entityNBT == null) return 1;
        List<String> selected = getSelectedCubeIds(dropper);
        int stored = dropper.entityNBT.contains(OUTPUT_COUNT_NBT)
                ? dropper.entityNBT.getInt(OUTPUT_COUNT_NBT)
                : 1;
        if (!selected.isEmpty() && dropper.entityNBT.contains(CUBE_QUANTITIES_NBT, 9)) {
            int total = selectionCountTotal(readSelectionCounts(dropper.entityNBT, selected.size()));
            if (total > 0) {
                // A single selected type can safely recover from an older stale quantity list by
                // honoring the larger mirrored total as repeated copies of that same cube.
                if (selected.size() == 1) total = Math.max(total, stored);
                return sanitizeRuntimeOutputCount(total);
            }
        }
        return sanitizeRuntimeOutputCount(stored);
    }

    /** Runtime output counts are not capped. */
    public static int sanitizeRuntimeOutputCount(int count) {
        return Math.max(1, count);
    }

    public static void setOutputCount(CubeDropperTileEntity dropper, int count) {
        if (dropper == null || dropper.entityNBT == null) return;
        List<String> selected = getSelectedCubeIds(dropper);
        if (!selected.isEmpty() && dropper.entityNBT.contains(CUBE_QUANTITIES_NBT, 9)) {
            int total = selectionCountTotal(readSelectionCounts(dropper.entityNBT, selected.size()));
            dropper.entityNBT.putInt(OUTPUT_COUNT_NBT, Math.max(1, total));
        } else {
            int minimum = Math.max(1, selected.size());
            dropper.entityNBT.putInt(OUTPUT_COUNT_NBT, Math.max(minimum, sanitizeRuntimeOutputCount(count)));
        }
        dropper.setChanged();
    }

    public static boolean respawnsIndividually(CubeDropperTileEntity dropper) {
        return dropper != null && dropper.entityNBT != null
                && dropper.entityNBT.getBoolean(RESPAWN_INDIVIDUALLY_NBT);
    }

    public static void setRespawnsIndividually(CubeDropperTileEntity dropper, boolean individually) {
        if (dropper == null || dropper.entityNBT == null) return;
        dropper.entityNBT.putBoolean(RESPAWN_INDIVIDUALLY_NBT, individually);
        dropper.setChanged();
    }

    public static boolean applyIcePick(CubeDropperTileEntity dropper, CompoundNBT data) {
        if (dropper == null || data == null || dropper.entityNBT == null) return false;
        List<String> selected = getSelectedCubeIds(dropper);
        if (data.getBoolean(MULTI_ICE_PICK_NBT) && selected.size() > 1
                && data.contains(CUBE_ICE_PICK_OPTIONS_NBT, 9)) {
            return applyMultiIcePick(dropper, data, selected);
        }

        Entity template = loadTemplate(dropper);
        if (template == null || !IcePickConfig.isSupported(template)) return false;
        CompoundNBT dropperData = sanitizeIcePickTemplateData(data);
        IcePickConfig.applyIcePick(template, dropperData);

        List<CompoundNBT> stored = readIcePickOptions(dropper.entityNBT);
        if (!selected.isEmpty()) {
            replaceIcePickOption(stored, 0, selected.get(0), snapshotForStoredIcePick(selected.get(0), 0, template));
            writeIcePickOptions(dropper.entityNBT, stored);
        }
        saveTemplate(dropper, template);
        mirrorToStockedEntities(dropper, entity -> IcePickConfig.applyIcePick(entity, dropperData));
        return true;
    }

    private static boolean applyMultiIcePick(CubeDropperTileEntity dropper, CompoundNBT data, List<String> selected) {
        List<CompoundNBT> existing = readIcePickOptions(dropper.entityNBT);
        boolean[] usedExisting = new boolean[existing.size()];
        List<CompoundNBT> stored = new ArrayList<>();
        for (int slot = 0; slot < selected.size(); slot++) {
            String id = selected.get(slot);
            CompoundNBT requested = findIcePickOption(data, slot, id);
            if (requested == null) {
                int existingIndex = findReusableOptionIndex(existing, usedExisting, selected, slot, id, ICE_PICK_ENTITY_ID_NBT);
                if (existingIndex >= 0) {
                    usedExisting[existingIndex] = true;
                    requested = existing.get(existingIndex).copy();
                }
            }
            if (requested == null) requested = createIcePickSnapshot(dropper.getLevel(), id, slot);
            if (requested == null) continue;
            CompoundNBT sanitized = sanitizeIcePickTemplateData(requested);
            sanitized.putString(ICE_PICK_ENTITY_ID_NBT, id);
            sanitized.putInt(SELECTION_SLOT_NBT, slot);
            stored.add(sanitized);
        }
        writeIcePickOptions(dropper.entityNBT, stored);

        // Keep selection #1 encoded in PortalMod's legacy root template too.
        if (!selected.isEmpty()) {
            CompoundNBT first = findOptionBySlot(stored, 0, selected.get(0), ICE_PICK_ENTITY_ID_NBT);
            Entity template = loadTemplate(dropper);
            if (template != null && first != null && IcePickConfig.isSupported(template)) {
                IcePickConfig.applyIcePick(template, first);
                saveTemplate(dropper, template);
            }
        }

        mirrorTrackedBySelection(dropper, selected, (slot, entity) -> {
            CompoundNBT option = findOptionBySlot(stored, slot, selected.get(slot), ICE_PICK_ENTITY_ID_NBT);
            if (option != null) IcePickConfig.applyIcePick(entity, option);
        });
        dropper.setChanged();
        return true;
    }

    private static CompoundNBT snapshotForStoredIcePick(String entityId, int selectionSlot, Entity entity) {
        CompoundNBT snapshot = IcePickConfig.snapshot(entity);
        snapshot.putString(ICE_PICK_ENTITY_ID_NBT, entityId);
        snapshot.putInt(SELECTION_SLOT_NBT, selectionSlot);
        return snapshot;
    }

    private static void replaceIcePickOption(List<CompoundNBT> options, int selectionSlot, String entityId, CompoundNBT replacement) {
        if (options == null || replacement == null) return;
        replacement.putString(ICE_PICK_ENTITY_ID_NBT, entityId);
        replacement.putInt(SELECTION_SLOT_NBT, selectionSlot);
        for (int i = 0; i < options.size(); i++) {
            CompoundNBT option = options.get(i);
            if (entityId.equals(option.getString(ICE_PICK_ENTITY_ID_NBT))
                    && option.contains(SELECTION_SLOT_NBT)
                    && option.getInt(SELECTION_SLOT_NBT) == selectionSlot) {
                options.set(i, replacement);
                return;
            }
        }
        options.add(replacement);
    }

    /** Freeze is an entity-instance option, never a dropper-template option. */
    private static CompoundNBT sanitizeIcePickTemplateData(CompoundNBT data) {
        CompoundNBT sanitized = data == null ? new CompoundNBT() : data.copy();
        int flags = sanitized.getInt("Flags") & ~IcePickConfig.FREEZE;
        if ((flags & IcePickConfig.LIVING) != 0) {
            sanitized.putBoolean("Disabled", false);
            sanitized.putBoolean("NoCollide", false);
        }
        sanitized.putInt("Flags", flags);
        return sanitized;
    }

    public static boolean applyHammer(CubeDropperTileEntity dropper, CompoundNBT data) {
        if (dropper == null || data == null) return false;

        // Apply Cube Selection first because an empty dropper has no template to edit until this step.
        applyCubeSelection(dropper, data);
        boolean hasPerCubeOptions = data.contains(CUBE_OPTIONS_NBT, 9);
        if (hasPerCubeOptions) applyCubeOptions(dropper, data);
        Entity template = loadTemplate(dropper);
        if (template == null) return data.contains(CUBE_SELECTION_NBT, 9);
        if (!IcePickConfig.isSupported(template)) return false;

        if (!hasPerCubeOptions && IcePickConfig.isChannelCapable(template) && data.contains("Channel", 8)) {
            IcePickConfig.setChannel(template, data.getString("Channel"));
        }
        if (!hasPerCubeOptions && (data.contains("Timed") || data.contains("TimeSeconds") || data.contains("Permanent"))) {
            CubeTimerConfig.applySnapshot(template, data);
        }
        if (!hasPerCubeOptions) RedirectionCubeConfig.applySnapshot(template, data);
        setOutputCount(dropper, data.getInt("DropCount"));
        setRespawnsIndividually(dropper, data.getBoolean("RespawnIndividually"));
        saveTemplate(dropper, template);
        if (!hasPerCubeOptions) {
            mirrorToStockedEntities(dropper, entity -> {
                if (IcePickConfig.isChannelCapable(entity) && data.contains("Channel", 8)) {
                    IcePickConfig.setChannel(entity, data.getString("Channel"));
                }
                if (data.contains("Timed") || data.contains("TimeSeconds") || data.contains("Permanent")) {
                    CubeTimerConfig.applySnapshot(entity, data);
                }
                RedirectionCubeConfig.applySnapshot(entity, data);
            });
        }
        return true;
    }

    private static void applyCubeOptions(CubeDropperTileEntity dropper, CompoundNBT data) {
        if (dropper == null || dropper.entityNBT == null || data == null || !data.contains(CUBE_OPTIONS_NBT, 9)) return;
        List<String> selected = getSelectedCubeIds(dropper);
        List<CompoundNBT> sanitized = new ArrayList<>();
        for (int slot = 0; slot < selected.size(); slot++) {
            String id = selected.get(slot);
            CompoundNBT requested = findCubeOption(data, slot, id);
            CompoundNBT capability = createOptionSnapshot(dropper.getLevel(), id, slot);
            if (capability == null || !isHammerConfigurableOption(capability)) continue;
            CompoundNBT option = capability;
            if (requested != null) {
                if (capability.getBoolean("Timed")) {
                    option.putBoolean("Timed", true);
                    option.putBoolean("Permanent", requested.getBoolean("Permanent"));
                    option.putInt("TimeSeconds", Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS, requested.getInt("TimeSeconds"))));
                }
                if (capability.getBoolean("ChannelCapable")) {
                    option.putBoolean("ChannelCapable", true);
                    option.putString("Channel", IcePickConfig.sanitizeChannel(requested.getString("Channel")));
                }
                if (capability.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
                    option.putBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT, true);
                    option.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, RedirectionCubeConfig.clampLaserDistance(
                            requested.contains(RedirectionCubeConfig.RANGE_VALUE_NBT, 99)
                                    ? requested.getInt(RedirectionCubeConfig.RANGE_VALUE_NBT)
                                    : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE));
                }
                if (capability.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
                    option.putBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT, true);
                    option.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, RedirectionCubeConfig.clampBendDistance(
                            requested.contains(RedirectionCubeConfig.BEND_VALUE_NBT, 99)
                                    ? requested.getDouble(RedirectionCubeConfig.BEND_VALUE_NBT)
                                    : RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE));
                }
            }
            option.putString(OPTION_ENTITY_ID_NBT, id);
            option.putInt(SELECTION_SLOT_NBT, slot);
            sanitized.add(option);
        }
        writeCubeOptions(dropper.entityNBT, sanitized);
        if (!selected.isEmpty()) {
            CompoundNBT first = findOptionBySlot(sanitized, 0, selected.get(0), OPTION_ENTITY_ID_NBT);
            if (first != null) applyOptionToSpawnNbt(dropper.entityNBT, first);
        }
        mirrorTrackedBySelection(dropper, selected, (slot, entity) -> {
            CompoundNBT option = findOptionBySlot(sanitized, slot, selected.get(slot), OPTION_ENTITY_ID_NBT);
            if (option == null) return;
            if (option.getBoolean("Timed")) CubeTimerConfig.applySnapshot(entity, option);
            if (option.getBoolean("ChannelCapable") && IcePickConfig.isChannelCapable(entity)) {
                IcePickConfig.setChannel(entity, option.getString("Channel"));
            }
            RedirectionCubeConfig.applySnapshot(entity, option);
        });
        dropper.setChanged();
    }

    /** Applies the ordered Cube Selection list. */
    private static void applyCubeSelection(CubeDropperTileEntity dropper, CompoundNBT data) {
        if (!data.contains(CUBE_SELECTION_NBT, 9)) return;
        List<String> requested = validateSelection(dropper, readSelectionList(data));
        if (requested.isEmpty()) {
            // An explicitly empty list means "leave this dropper empty".
            if (dropper.entityNBT != null) {
                dropper.removeAllEntities();
                dropper.entityNBT = null;
                dropper.openTicks = 0;
                dropper.wasActive = false;
                World level = dropper.getLevel();
                if (level != null && dropper.getBlockState().getBlock() instanceof CubeDropperBlock) {
                    ((CubeDropperBlock)dropper.getBlockState().getBlock()).setOpen(
                            false, dropper.getBlockState(), level, dropper.getBlockPos());
                }
                dropper.setChanged();
            }
            return;
        }

        List<String> oldSelection = getSelectedCubeIds(dropper);
        List<Integer> oldCounts = dropper.entityNBT == null
                ? new ArrayList<>() : readSelectionCounts(dropper.entityNBT, oldSelection.size());
        List<Integer> requestedCounts = readSelectionCounts(data, requested.size());
        int requestedCount = Math.max(1, selectionCountTotal(requestedCounts));
        List<CompoundNBT> oldIcePickOptions = dropper.entityNBT == null
                ? new ArrayList<>() : readIcePickOptions(dropper.entityNBT);
        boolean changed = !oldSelection.equals(requested) || !oldCounts.equals(requestedCounts);
        boolean individually = data.getBoolean("RespawnIndividually");

        boolean firstChanged = oldSelection.isEmpty() || !oldSelection.get(0).equals(requested.get(0));
        // Preserve the full configured template only while the first selected cube stays the same.
        CompoundNBT root = dropper.entityNBT == null || firstChanged
                ? new CompoundNBT() : dropper.entityNBT.copy();
        root.putString("id", requested.get(0));
        writeSelectionList(root, requested);
        writeSelectionCounts(root, requestedCounts, requested.size());
        List<CompoundNBT> retainedIcePickOptions = reconcileOptionsForSelection(
                oldIcePickOptions, requested, ICE_PICK_ENTITY_ID_NBT);
        writeIcePickOptions(root, retainedIcePickOptions);
        CompoundNBT firstIcePick = requested.isEmpty() ? null
                : findOptionBySlot(retainedIcePickOptions, 0, requested.get(0), ICE_PICK_ENTITY_ID_NBT);
        if (firstIcePick != null) IcePickConfig.writeDropperSnapshotToEntityNbt(root, firstIcePick);
        root.putInt(OUTPUT_COUNT_NBT, sanitizeRuntimeOutputCount(requestedCount));
        root.putBoolean(RESPAWN_INDIVIDUALLY_NBT, individually);
        stripSpawnIdentity(root);

        if (changed && dropper.entityNBT != null) {
            dropper.removeAllEntities();
            // End any in-flight batch.
            dropper.openTicks = 0;
            dropper.wasActive = false;
            World level = dropper.getLevel();
            if (level != null && dropper.getBlockState().getBlock() instanceof CubeDropperBlock) {
                ((CubeDropperBlock)dropper.getBlockState().getBlock()).setOpen(
                        false, dropper.getBlockState(), level, dropper.getBlockPos());
            }
        }
        dropper.entityNBT = root;
        dropper.setChanged();
    }

    public static boolean isSupportedCubeEntity(Entity entity) {
        if (entity instanceof Cube) return true;
        if (entity == null) return false;
        ResourceLocation id = ForgeRegistries.ENTITIES.getKey(entity.getType());
        return APERTUREPROPS_REDIRECTION_CUBE.equals(id) || isExperimentalDualSpawnEntityId(id);
    }

    private static boolean isSupportedCubeId(ResourceLocation id) {
        return id != null && ("portalmod".equals(id.getNamespace())
                || "glacier".equals(id.getNamespace())
                || "portalmodadditions".equals(id.getNamespace())
                || APERTUREPROPS_REDIRECTION_CUBE.equals(id)
                || isExperimentalDualSpawnEntityId(id));
    }

    /** Runtime allow-list for addon entities exposed under Cube Selection -> Dual Spawn (Experimental). */
    private static boolean isExperimentalDualSpawnEntityId(ResourceLocation id) {
        if (id == null) return false;
        String namespace = id.getNamespace();
        String path = id.getPath().toLowerCase(java.util.Locale.ROOT);
        if ("apertureprops".equals(namespace)) {
            return path.contains("schrodinger") || path.contains("schroedinger");
        }
        if (!"portalmodadditions".equals(namespace)) return false;
        return path.contains("kity")
                || path.contains("kitty")
                || path.contains("nyan")
                || ((path.contains("schrodinger") || path.contains("schroedinger"))
                    && (path.contains("catcher") || path.contains("giga")));
    }

    private static List<String> validateSelection(CubeDropperTileEntity dropper, List<String> requested) {
        List<String> valid = new ArrayList<>();
        World level = dropper == null ? null : dropper.getLevel();
        if (level == null || requested == null) return valid;
        for (String raw : requested) {
            if (valid.size() >= MAX_SELECTED_CUBES) break;
            ResourceLocation id;
            try {
                id = new ResourceLocation(raw);
            } catch (RuntimeException ignored) {
                continue;
            }
            if (!isSupportedCubeId(id)) continue;
            EntityType<?> type = ForgeRegistries.ENTITIES.getValue(id);
            if (type == null) continue;
            Entity probe = type.create(level);
            if (!isSupportedCubeEntity(probe)) continue;
            String normalized = id.toString();
            valid.add(normalized);
        }
        return valid;
    }

    @Nullable
    private static CompoundNBT findOptionBySlot(List<CompoundNBT> options, int slot, String entityId, String idKey) {
        if (options == null || entityId == null) return null;
        CompoundNBT legacy = null;
        for (CompoundNBT option : options) {
            if (option == null || !entityId.equals(option.getString(idKey))) continue;
            if (option.contains(SELECTION_SLOT_NBT) && option.getInt(SELECTION_SLOT_NBT) == slot) return option;
            if (!option.contains(SELECTION_SLOT_NBT) && legacy == null) legacy = option;
        }
        return legacy;
    }

    private static int findReusableOptionIndex(List<CompoundNBT> options, boolean[] used, List<String> selected,
                                               int slot, String entityId, String idKey) {
        if (options == null || used == null || entityId == null) return -1;
        for (int i = 0; i < options.size(); i++) {
            CompoundNBT option = options.get(i);
            if (!used[i] && entityId.equals(option.getString(idKey))
                    && option.contains(SELECTION_SLOT_NBT)
                    && option.getInt(SELECTION_SLOT_NBT) == slot) return i;
        }
        for (int i = 0; i < options.size(); i++) {
            CompoundNBT option = options.get(i);
            if (!used[i] && entityId.equals(option.getString(idKey)) && !option.contains(SELECTION_SLOT_NBT)) return i;
        }
        for (int i = 0; i < options.size(); i++) {
            CompoundNBT option = options.get(i);
            if (!used[i] && entityId.equals(option.getString(idKey))
                    && !optionReservedForOwnSlot(option, selected, idKey, slot)) return i;
        }
        return -1;
    }

    /** Prevent a newly-added duplicate from stealing the profile that already belongs to another still-valid numbered slot. */
    private static boolean optionReservedForOwnSlot(CompoundNBT option, List<String> selected,
                                                     String idKey, int targetSlot) {
        if (option == null || selected == null || !option.contains(SELECTION_SLOT_NBT)) return false;
        int oldSlot = option.getInt(SELECTION_SLOT_NBT);
        if (oldSlot == targetSlot || oldSlot < 0 || oldSlot >= selected.size()) return false;
        String id = option.getString(idKey);
        return !id.isEmpty() && id.equals(selected.get(oldSlot));
    }

    private static List<CompoundNBT> reconcileOptionsForSelection(List<CompoundNBT> existing,
                                                                   List<String> selected, String idKey) {
        List<CompoundNBT> result = new ArrayList<>();
        if (selected == null) return result;
        List<CompoundNBT> source = existing == null ? new ArrayList<>() : existing;
        boolean[] used = new boolean[source.size()];
        for (int slot = 0; slot < selected.size(); slot++) {
            String id = selected.get(slot);
            int index = findReusableOptionIndex(source, used, selected, slot, id, idKey);
            if (index < 0) continue;
            used[index] = true;
            CompoundNBT option = source.get(index).copy();
            option.putString(idKey, id);
            option.putInt(SELECTION_SLOT_NBT, slot);
            result.add(option);
        }
        return result;
    }

    public static void mergeItemEntityTag(CubeDropperTileEntity dropper, CompoundNBT entityTag) {
        if (dropper == null || dropper.entityNBT == null || entityTag == null || entityTag.isEmpty()) return;
        String id = dropper.entityNBT.getString("id");
        int count = getOutputCount(dropper);
        boolean respawnIndividually = respawnsIndividually(dropper);
        List<String> selected = getSelectedCubeIds(dropper);
        List<Integer> selectionCounts = readSelectionCounts(dropper.entityNBT, selected.size());
        List<CompoundNBT> cubeOptions = readCubeOptions(dropper.entityNBT);
        List<CompoundNBT> icePickOptions = readIcePickOptions(dropper.entityNBT);
        dropper.entityNBT.merge(entityTag.copy());
        dropper.entityNBT.putString("id", id);
        dropper.entityNBT.putInt(OUTPUT_COUNT_NBT, count);
        dropper.entityNBT.putBoolean(RESPAWN_INDIVIDUALLY_NBT, respawnIndividually);
        writeSelectionList(dropper.entityNBT, selected);
        writeSelectionCounts(dropper.entityNBT, selectionCounts, selected.size());
        writeCubeOptions(dropper.entityNBT, cubeOptions);
        writeIcePickOptions(dropper.entityNBT, icePickOptions);
        stripSpawnIdentity(dropper.entityNBT);
        dropper.setChanged();
    }

    public static void saveTemplate(CubeDropperTileEntity dropper, Entity entity) {
        if (dropper == null || entity == null || dropper.entityNBT == null) return;
        int count = getOutputCount(dropper);
        boolean respawnIndividually = respawnsIndividually(dropper);
        List<String> selected = getSelectedCubeIds(dropper);
        List<Integer> selectionCounts = readSelectionCounts(dropper.entityNBT, selected.size());
        List<CompoundNBT> cubeOptions = readCubeOptions(dropper.entityNBT);
        List<CompoundNBT> icePickOptions = readIcePickOptions(dropper.entityNBT);
        String id = dropper.entityNBT.getString("id");
        CompoundNBT saved = new CompoundNBT();
        if (!entity.save(saved)) return;
        saved.putString("id", id);
        saved.putInt(OUTPUT_COUNT_NBT, count);
        saved.putBoolean(RESPAWN_INDIVIDUALLY_NBT, respawnIndividually);
        writeSelectionList(saved, selected);
        writeSelectionCounts(saved, selectionCounts, selected.size());
        writeCubeOptions(saved, cubeOptions);
        writeIcePickOptions(saved, icePickOptions);
        stripSpawnIdentity(saved);
        dropper.entityNBT = saved;
        dropper.setChanged();
    }

    private static void stripSpawnIdentity(CompoundNBT nbt) {
        nbt.remove("UUID");
        nbt.remove("UUIDMost");
        nbt.remove("UUIDLeast");
        nbt.remove("Pos");
        nbt.remove("Motion");
        nbt.remove("Rotation");
        nbt.remove("Passengers");
    }

    private static void mirrorTrackedBySelection(CubeDropperTileEntity dropper, List<String> selected,
                                                 SlotEntityAction action) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null || selected == null || selected.isEmpty()) return;
        ServerWorld server = (ServerWorld)level;
        for (int tracked = 0; tracked < dropper.entityUUIDs.size(); tracked++) {
            UUID uuid = dropper.entityUUIDs.get(tracked);
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null || !IcePickConfig.isSupported(entity)) continue;
            int slot;
            CompoundNBT persistent = entity.getPersistentData();
            if (persistent.contains("GlacierDropperSelectionSlot", 3)) {
                slot = Math.floorMod(persistent.getInt("GlacierDropperSelectionSlot"), selected.size());
            } else {
                slot = selectionSlotForOutputIndex(dropper.entityNBT, tracked);
            }
            ResourceLocation typeId = ForgeRegistries.ENTITIES.getKey(entity.getType());
            if (typeId == null || !selected.get(slot).equals(typeId.toString())) {
                // If stale/missing tracked UUIDs disturbed list alignment, do not apply another duplicate slot's profile to the wrong entity.
                continue;
            }
            action.apply(slot, entity);
        }
    }

    private static void mirrorToStockedEntities(CubeDropperTileEntity dropper, EntityAction action) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return;
        ServerWorld server = (ServerWorld)level;
        for (UUID uuid : new ArrayList<>(dropper.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity != null && IcePickConfig.isSupported(entity)
                    && CubeDropperStateHelper.isInsideDropper(entity)) {
                action.apply(entity);
            }
        }
    }

    /** Reasserts template-owned behavior on freshly created cubes still inside the chamber. */
    public static void reassertSpawnedTemplateBehavior(CubeDropperTileEntity dropper) {
        reassertSpawnedTemplateBehavior(dropper, dropper == null ? null : dropper.entityNBT);
    }

    public static void reassertSpawnedTemplateBehavior(CubeDropperTileEntity dropper, CompoundNBT spawnTemplate) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null || spawnTemplate == null) return;
        ServerWorld server = (ServerWorld)level;
        for (UUID uuid : new ArrayList<>(dropper.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null || !IcePickConfig.isSupported(entity)
                    || !CubeDropperStateHelper.isInsideDropper(entity)) {
                continue;
            }
            IcePickConfig.reassertDropperLivingState(entity, spawnTemplate);
        }
    }

    /** Removes the previous released batch while preserving cubes still stocked in the chamber. */
    public static void fizzleReleasedEntities(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return;
        ServerWorld server = (ServerWorld)level;
        List<UUID> remove = new ArrayList<>();
        boolean openBatch = dropper.openTicks > 0;
        UUID stockedUuid = null;
        if (!openBatch) {
            for (int i = dropper.entityUUIDs.size() - 1; i >= 0; i--) {
                UUID candidate = dropper.entityUUIDs.get(i);
                Entity candidateEntity = candidate == null ? null : server.getEntity(candidate);
                if (candidateEntity != null && CubeDropperStateHelper.isInsideDropper(candidateEntity)) {
                    stockedUuid = candidate;
                    break;
                }
            }
        }
        for (UUID uuid : new ArrayList<>(dropper.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null) {
                remove.add(uuid);
                continue;
            }
            if (!openBatch && uuid.equals(stockedUuid)) continue;
            if (entity instanceof TestElementEntity) ((TestElementEntity)entity).startFizzling();
            else if (entity.isAlive()) entity.remove();
            remove.add(uuid);
        }
        dropper.entityUUIDs.removeAll(remove);
        dropper.setChanged();
    }


    /** True while any living PortalMod/Glacier cube still physically overlaps the dropper's 2x2x2 chamber. */
    public static boolean isCubeStillClearingDropper(CubeDropperTileEntity dropper) {
        return isCubeStillClearingDropper(dropper, null);
    }

    /** Variant used by WAIT reset pulses so the old batch may visibly fizzle while the new batch starts. */
    public static boolean isCubeStillClearingDropper(CubeDropperTileEntity dropper, List<UUID> ignoredCubeUuids) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld)) return false;
        BlockPos main = dropper.getBlockPos();
        AxisAlignedBB chamber = new AxisAlignedBB(
                main.getX(), main.getY() - 1.0D, main.getZ(),
                main.getX() + 2.0D, main.getY() + 1.0D, main.getZ() + 2.0D
        ).inflate(0.01D);
        return !level.getEntities((Entity)null, chamber, entity ->
                isSupportedCubeEntity(entity)
                        && entity.isAlive()
                        && (ignoredCubeUuids == null || !ignoredCubeUuids.contains(entity.getUUID()))
                        && entity.getBoundingBox().intersects(chamber)).isEmpty();
    }

    /** Door-only clearance check. */
    public static boolean isTrackedCubeStillExitingDropper(CubeDropperTileEntity dropper, List<UUID> ignoredCubeUuids) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return false;
        ServerWorld server = (ServerWorld)level;
        BlockPos main = dropper.getBlockPos();
        AxisAlignedBB exitCorridor = new AxisAlignedBB(
                main.getX(), main.getY() - 2.0D, main.getZ(),
                main.getX() + 2.0D, main.getY() + 1.0D, main.getZ() + 2.0D
        ).inflate(0.01D);
        for (UUID uuid : dropper.entityUUIDs) {
            if (uuid == null || (ignoredCubeUuids != null && ignoredCubeUuids.contains(uuid))) continue;
            Entity entity = server.getEntity(uuid);
            if (isSupportedCubeEntity(entity) && entity.isAlive() && entity.getBoundingBox().intersects(exitCorridor)) return true;
        }
        return false;
    }

    /** True while a released/external cube still occupies the one-block-tall output slab directly below the dropper's 2x2 footprint. */
    public static boolean isOutputSpaceBlockedByCube(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld)) return false;
        BlockPos main = dropper.getBlockPos();
        AxisAlignedBB outputSlab = new AxisAlignedBB(
                main.getX(), main.getY() - 2.0D, main.getZ(),
                main.getX() + 2.0D, main.getY() - 1.0D, main.getZ() + 2.0D
        );
        return !level.getEntities((Entity)null, outputSlab, entity ->
                isSupportedCubeEntity(entity) && entity.isAlive() && !CubeDropperStateHelper.isInsideDropper(entity)).isEmpty();
    }

    /** Automatic batches should remain one continuous open-door release while their own cubes are actively falling through the protected slab. */
    public static boolean isAutomaticOutputSpaceBlockedByCube(CubeDropperTileEntity dropper) {
        return isAutomaticOutputSpaceBlockedByCube(dropper, null, false);
    }

    /** Variant used by WAIT reset pulses so the old batch may fizzle concurrently with the new deployment. */
    public static boolean isAutomaticOutputSpaceBlockedByCube(CubeDropperTileEntity dropper, List<UUID> ignoredCubeUuids) {
        return isAutomaticOutputSpaceBlockedByCube(dropper, ignoredCubeUuids, false);
    }

    /** During an active automatic multi-output script, cubes already issued by THIS dropper must not terminate the remainder of their own. */
    public static boolean isAutomaticOutputSpaceBlockedByCube(CubeDropperTileEntity dropper,
                                                               List<UUID> ignoredCubeUuids,
                                                               boolean ignoreOwnReleasedBatch) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld)) return false;
        BlockPos main = dropper.getBlockPos();
        AxisAlignedBB outputSlab = new AxisAlignedBB(
                main.getX(), main.getY() - 2.0D, main.getZ(),
                main.getX() + 2.0D, main.getY() - 1.0D, main.getZ() + 2.0D
        );
        return !level.getEntities((Entity)null, outputSlab, entity -> {
            if (!isSupportedCubeEntity(entity) || !entity.isAlive() || CubeDropperStateHelper.isInsideDropper(entity)) return false;
            if (ignoredCubeUuids != null && ignoredCubeUuids.contains(entity.getUUID())) return false;
            // Own released cubes are not a jam while they are actively falling
            // through the chute. Once one is grounded, colliding, or stationary
            // below it, that same cube MUST block the next output rather than
            // letting a latched button batch spawn another cube inside it.
            boolean ownReleasedCube = ignoreOwnReleasedBatch && dropper.entityUUIDs != null
                    && dropper.entityUUIDs.contains(entity.getUUID());
            if (ownReleasedCube && entity.getDeltaMovement().y < -0.035D
                    && !entity.isOnGround() && !entity.verticalCollision && !entity.horizontalCollision) {
                return false;
            }

            // A cube that has contacted geometry directly below the chute is a hard obstruction even if Minecraft still reports a small negative Y.
            if (entity.isOnGround() || entity.verticalCollision || entity.horizontalCollision) return true;

            double verticalSpeed = entity.getDeltaMovement().y;
            boolean activelyLeaving = verticalSpeed < -0.035D;
            return !activelyLeaving;
        }).isEmpty();
    }

    public static int countStockedEntities(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return 0;
        ServerWorld server = (ServerWorld)level;
        int count = 0;
        for (UUID uuid : dropper.entityUUIDs) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity != null && CubeDropperStateHelper.isInsideDropper(entity)) count++;
        }
        return count;
    }

    /** Number of tracked output cubes that have actually left the dropper chamber. */
    public static int countReleasedEntities(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return 0;
        ServerWorld server = (ServerWorld)level;
        int count = 0;
        for (UUID uuid : dropper.entityUUIDs) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity != null && entity.isAlive() && !CubeDropperStateHelper.isInsideDropper(entity)) count++;
        }
        return count;
    }

    /** Gives assisted downward ejection only to cubes that actually need it. */
    public static void ejectOpenChamberEntities(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null || dropper.openTicks <= 0) return;
        ServerWorld server = (ServerWorld)level;
        for (UUID uuid : new ArrayList<>(dropper.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null || !entity.isAlive() || !CubeDropperStateHelper.isInsideOpenDropper(entity)) continue;
            if (!requiresDropperEjectionAssist(entity)) continue;

            net.minecraft.util.math.vector.Vector3d motion = entity.getDeltaMovement();
            double downward = Math.min(motion.y - 0.08D, -0.22D);
            entity.setDeltaMovement(motion.x * 0.92D, downward, motion.z * 0.92D);
            entity.fallDistance = 0.0F;
            entity.hasImpulse = true;
        }
    }

    private static boolean requiresDropperEjectionAssist(Entity entity) {
        if (!(entity instanceof Cube)) return false;
        if (IcePickConfig.isZeroGravity(entity)) return true;
        return entity instanceof SpaceCube && ((SpaceCube)entity).hasNativeSpaceCubePhysics();
    }

    public static void activatePendingChannels(CubeDropperTileEntity dropper) {
        World level = dropper == null ? null : dropper.getLevel();
        if (!(level instanceof ServerWorld) || dropper.entityUUIDs == null) return;
        ServerWorld server = (ServerWorld)level;
        for (UUID uuid : dropper.entityUUIDs) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity instanceof SchrodingersCube) {
                ((SchrodingersCube)entity).activatePendingDropperSchrodingerChannel();
            }
        }
    }

    private interface EntityAction {
        void apply(Entity entity);
    }

    private interface SlotEntityAction {
        void apply(int slot, Entity entity);
    }
}
