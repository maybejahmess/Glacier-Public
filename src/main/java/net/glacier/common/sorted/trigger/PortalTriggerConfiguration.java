package net.glacier.common.sorted.trigger;

import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.math.BlockPos;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import net.portalmod.common.sorted.trigger.TriggerType;

/** Hammer snapshot/apply bridge for PortalMod's built-in Trigger block entity. */
public final class PortalTriggerConfiguration {
    public static final String TARGET_TRIGGER_NBT = "TargetPortalTrigger";
    public static final String TARGET_POS_NBT = "PortalTriggerPos";
    public static final String TYPE_NBT = "PortalTriggerType";
    public static final String BOUNDARY_COUNT_NBT = "BoundaryCount";
    public static final String BOUNDARIES_NBT = "BoundarySlots";
    public static final String BOUNDARY_EDIT_INDEX_NBT = "BoundaryEditIndex";
    public static final int MAX_BOUNDARIES = TriggerQuarterFieldAccess.MAX_BOUNDARIES;

    private PortalTriggerConfiguration() {}

    public static int boundaryCount(CompoundNBT data) {
        return data == null ? 1 : Math.max(1, Math.min(MAX_BOUNDARIES,
                data.contains(BOUNDARY_COUNT_NBT, 3) ? data.getInt(BOUNDARY_COUNT_NBT) : 1));
    }
    public static int boundaryEditIndex(CompoundNBT data) {
        int count = boundaryCount(data);
        int index = data != null && data.contains(BOUNDARY_EDIT_INDEX_NBT, 3) ? data.getInt(BOUNDARY_EDIT_INDEX_NBT) : 0;
        return Math.max(0, Math.min(count - 1, index));
    }
    public static void setBoundaryEditIndex(CompoundNBT data, int index) {
        if (data != null) data.putInt(BOUNDARY_EDIT_INDEX_NBT,
                Math.max(0, Math.min(boundaryCount(data) - 1, index)));
    }
    public static int boundaryMode(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return 0;
        ListNBT list = data.getList(BOUNDARIES_NBT, 10);
        if (index < list.size() && list.getCompound(index).contains("Mode",3))
            return Math.max(0, Math.min(2, list.getCompound(index).getInt("Mode")));
        String type = data.getString(TYPE_NBT);
        return "portal".equalsIgnoreCase(type) ? 2 : "mob".equalsIgnoreCase(type) ? 1 : 0;
    }
    public static void setBoundaryMode(CompoundNBT data, int index, int mode) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return;
        ListNBT list = boundaryList(data);
        list.getCompound(index).putInt("Mode", Math.max(0, Math.min(2, mode)));
        data.put(BOUNDARIES_NBT, list);
        if (index == 0) data.putString(TYPE_NBT, mode == 2 ? "portal" : mode == 1 ? "mob" : "player");
    }
    public static void loadBoundaryModeIntoRoot(CompoundNBT data, int index) {
        if (data == null) return;
        setBoundaryEditIndex(data, index);
        int mode = boundaryMode(data, boundaryEditIndex(data));
        data.putString(TYPE_NBT, mode == 2 ? "portal" : mode == 1 ? "mob" : "player");
    }
    public static void storeRootModeIntoBoundary(CompoundNBT data, int index) {
        if (data == null) return;
        String type = data.getString(TYPE_NBT);
        setBoundaryMode(data, index, "portal".equalsIgnoreCase(type) ? 2 : "mob".equalsIgnoreCase(type) ? 1 : 0);
    }
    public static boolean boundaryHasField(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return false;
        ListNBT list = data.getList(BOUNDARIES_NBT, 10);
        if (index < list.size()) return list.getCompound(index).getBoolean("HasBoundary");
        return index == 0 && data.getBoolean("HasBoundary");
    }
    private static ListNBT boundaryList(CompoundNBT data) {
        ListNBT old = data == null ? new ListNBT() : data.getList(BOUNDARIES_NBT, 10);
        int count = boundaryCount(data);
        ListNBT out = new ListNBT();
        for (int i = 0; i < count; i++) {
            CompoundNBT entry = i < old.size() ? old.getCompound(i).copy() : new CompoundNBT();
            if (i == 0 && !entry.contains("HasBoundary")) entry.putBoolean("HasBoundary", data != null && data.getBoolean("HasBoundary"));
            if (!entry.contains("HasBoundary")) entry.putBoolean("HasBoundary", false);
            if (!entry.contains("Mode",3)) {
                String type = data == null ? "player" : data.getString(TYPE_NBT);
                entry.putInt("Mode", "portal".equalsIgnoreCase(type) ? 2 : "mob".equalsIgnoreCase(type) ? 1 : 0);
            }
            out.add(entry);
        }
        return out;
    }
    public static void setBoundaryCount(CompoundNBT data, int requested) {
        if (data == null) return;
        int edit = data.contains(BOUNDARY_EDIT_INDEX_NBT, 3) ? data.getInt(BOUNDARY_EDIT_INDEX_NBT) : 0;
        ListNBT old = boundaryList(data);
        int count = Math.max(1, Math.min(MAX_BOUNDARIES, requested));
        ListNBT out = new ListNBT();
        for (int i = 0; i < count; i++) {
            CompoundNBT entry = i < old.size() ? old.getCompound(i).copy() : new CompoundNBT();
            if (!entry.contains("HasBoundary")) entry.putBoolean("HasBoundary", false);
            if (!entry.contains("Mode",3)) entry.putInt("Mode", 0);
            out.add(entry);
        }
        data.putInt(BOUNDARY_COUNT_NBT, count);
        data.put(BOUNDARIES_NBT, out);
        data.putInt(BOUNDARY_EDIT_INDEX_NBT, Math.max(0, Math.min(count - 1, edit)));
        boolean any = false;
        for (int i = 0; i < out.size(); i++) any |= out.getCompound(i).getBoolean("HasBoundary");
        data.putBoolean("HasBoundary", any);
    }

    public static CompoundNBT snapshot(TriggerTileEntity trigger) {
        if (trigger == null || trigger.getLevel() == null) return null;
        CompoundNBT data = new CompoundNBT();
        data.putInt("EntityId", -1);
        data.putBoolean(TARGET_TRIGGER_NBT, true);
        data.putLong(TARGET_POS_NBT, trigger.getBlockPos().asLong());

        TriggerQuarterFieldAccess fields = trigger instanceof TriggerQuarterFieldAccess
                ? (TriggerQuarterFieldAccess)trigger : null;
        int count = fields == null ? 1 : fields.glacier$getBoundaryCount();
        data.putInt(BOUNDARY_COUNT_NBT, count);
        ListNBT list = new ListNBT();
        boolean any = false;
        for (int i = 0; i < count; i++) {
            boolean has = fields == null ? (i == 0 && trigger.hasField()) : fields.glacier$hasField(i);
            CompoundNBT entry = new CompoundNBT();
            entry.putBoolean("HasBoundary", has);
            entry.putInt("Mode", fields == null ? 0 : fields.glacier$getBoundaryMode(i));
            list.add(entry);
            any |= has;
        }
        data.put(BOUNDARIES_NBT, list);
        data.putBoolean("HasBoundary", any);
        data.putInt(BOUNDARY_EDIT_INDEX_NBT, 0);

        BlockState state = trigger.getLevel().getBlockState(trigger.getBlockPos());
        TriggerType type = state.hasProperty(TriggerBlock.TYPE) ? state.getValue(TriggerBlock.TYPE) : trigger.getTriggerType();
        boolean portalDetection = trigger instanceof PortalTriggerModeAccess
                && ((PortalTriggerModeAccess)trigger).glacier$isPortalDetection();
        data.putString(TYPE_NBT, portalDetection ? "portal" : type.getSerializedName());
        if (fields == null || count == 1) {
            ListNBT modes = data.getList(BOUNDARIES_NBT,10);
            if (!modes.isEmpty()) modes.getCompound(0).putInt("Mode", portalDetection ? 2 : type == TriggerType.MOB ? 1 : 0);
            data.put(BOUNDARIES_NBT,modes);
        }
        return data;
    }

    public static void applyHammer(TriggerTileEntity trigger, CompoundNBT data) {
        if (trigger == null || data == null || trigger.getLevel() == null) return;
        TriggerQuarterFieldAccess fields = trigger instanceof TriggerQuarterFieldAccess ? (TriggerQuarterFieldAccess)trigger : null;
        int count = boundaryCount(data);
        if (fields != null) {
            fields.glacier$setBoundaryCount(count);
            for (int i = 0; i < count; i++) fields.glacier$setBoundaryMode(i, boundaryMode(data, i));
        }

        int primaryMode = boundaryMode(data, 0);
        boolean portalDetection = primaryMode == 2;
        TriggerType requested = primaryMode == 0 ? TriggerType.PLAYER : TriggerType.MOB;

        BlockPos pos = trigger.getBlockPos();
        BlockState state = trigger.getLevel().getBlockState(pos);
        if (!state.hasProperty(TriggerBlock.TYPE)) return;
        if (state.getValue(TriggerBlock.TYPE) != requested) {
            trigger.getLevel().setBlockAndUpdate(pos, state.setValue(TriggerBlock.TYPE, requested));
        }
        if (trigger instanceof PortalTriggerModeAccess) {
            ((PortalTriggerModeAccess)trigger).glacier$setPortalDetection(portalDetection);
        }
        trigger.updateTriggerType();
        trigger.setChanged();
    }
}
