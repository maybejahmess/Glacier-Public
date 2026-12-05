package net.glacier.util;

import net.glacier.faithplate.FaithPlateMultiTargetAccess;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.faithplate.FaithPlateBlock;
import net.portalmod.common.sorted.faithplate.FaithPlateTileEntity;

import javax.annotation.Nullable;

/** Shared Hammer NBT contract for Glacier multi-target Faith Plates. */
public final class FaithPlateHammerConfiguration {
    public static final String TARGET_FAITH_PLATE_NBT = "GlacierHammerFaithPlate";
    public static final String TARGET_POS_NBT = "FaithPlatePos";
    public static final String TARGETS_NBT = "FaithPlateTargets";
    public static final String CONFIGURED_NBT = "Configured";
    public static final String TARGET_NBT = "Target";
    public static final String MASK_NBT = "Mask";

    public static final int PLAYERS = 1;
    public static final int CUBES = 1 << 1;
    public static final int MOBS = 1 << 2;
    public static final int OTHER_LIVING = 1 << 3;
    public static final int ALL = PLAYERS | CUBES | MOBS | OTHER_LIVING;
    public static final int MAX_TARGETS = 8;

    private FaithPlateHammerConfiguration() {}

    @Nullable
    public static FaithPlateTileEntity find(World world, BlockPos clicked) {
        if (world == null || clicked == null) return null;
        BlockState state = world.getBlockState(clicked);
        if (!(state.getBlock() instanceof FaithPlateBlock)) return null;
        FaithPlateBlock block = (FaithPlateBlock)state.getBlock();
        BlockPos tilePos = block.getUpperPos(state, clicked);
        TileEntity tile = world.getBlockEntity(tilePos);
        return tile instanceof FaithPlateTileEntity ? (FaithPlateTileEntity)tile : null;
    }

    public static CompoundNBT snapshot(FaithPlateTileEntity plate) {
        if (!(plate instanceof FaithPlateMultiTargetAccess)) return null;
        CompoundNBT data = ((FaithPlateMultiTargetAccess)plate).glacier$snapshotFaithPlateTargets();
        data.putBoolean(TARGET_FAITH_PLATE_NBT, true);
        data.putLong(TARGET_POS_NBT, plate.getBlockPos().asLong());
        return data;
    }

    public static void apply(FaithPlateTileEntity plate, CompoundNBT data) {
        if (!(plate instanceof FaithPlateMultiTargetAccess) || data == null
                || !data.getBoolean(TARGET_FAITH_PLATE_NBT)) return;
        ((FaithPlateMultiTargetAccess)plate).glacier$applyFaithPlateTargets(data);
        plate.setChanged();
        if (plate.getLevel() != null) {
            plate.getLevel().sendBlockUpdated(plate.getBlockPos(), plate.getBlockState(), plate.getBlockState(), 3);
        }
    }

    public static void beginNativeTargetSelection(FaithPlateTileEntity plate, ServerPlayerEntity player, int slot) {
        if (!(plate instanceof FaithPlateMultiTargetAccess) || player == null) return;
        ((FaithPlateMultiTargetAccess)plate).glacier$beginFaithPlateTargetConfiguration(player, clampSlot(slot));
    }

    public static int clampSlot(int slot) { return Math.max(0, Math.min(MAX_TARGETS - 1, slot)); }

    public static ListNBT targets(CompoundNBT data) {
        return data == null ? new ListNBT() : data.getList(TARGETS_NBT, 10);
    }

    public static void ensureSlots(CompoundNBT data, int count) {
        if (data == null) return;
        count = Math.max(1, Math.min(MAX_TARGETS, count));
        ListNBT list = targets(data);
        while (list.size() < count) {
            CompoundNBT entry = new CompoundNBT();
            entry.putBoolean(CONFIGURED_NBT, false);
            entry.putInt(MASK_NBT, ALL);
            list.add(entry);
        }
        while (list.size() > count) list.remove(list.size() - 1);
        data.put(TARGETS_NBT, list);
    }

    public static int mask(CompoundNBT entry) {
        if (entry == null) return ALL;
        return entry.contains(MASK_NBT) ? entry.getInt(MASK_NBT) & ALL : ALL;
    }
}
