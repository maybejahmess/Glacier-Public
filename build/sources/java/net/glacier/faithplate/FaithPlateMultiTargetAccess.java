package net.glacier.faithplate;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;

/** Bridge implemented on PortalMod's FaithPlateTileEntity by Glacier. */
public interface FaithPlateMultiTargetAccess {
    CompoundNBT glacier$snapshotFaithPlateTargets();
    void glacier$applyFaithPlateTargets(CompoundNBT data);
    void glacier$beginFaithPlateTargetConfiguration(ServerPlayerEntity player, int slot);
}
