package net.portalmod.mixin.glacier;

import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.CubeTimerConfig;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Preserves middle-click timer EntityTag data when a cube item is installed in a Cube Dropper. */
@Mixin(value = CubeDropperTileEntity.class, remap = false)
public abstract class CubeDropperEggNbtMixin {
    @Unique private int glacier$preservedOutputCount = 1;

    @Inject(method = "onEggClick", at = @At("HEAD"), require = 1)
    private void glacier$captureDropperOutputCount(ItemStack egg, PlayerEntity player, CallbackInfo ci) {
        this.glacier$preservedOutputCount = CubeDropperConfiguration.getOutputCount(
                (CubeDropperTileEntity)(Object)this);
    }

    @Inject(method = "onEggClick", at = @At("TAIL"), require = 1)
    private void glacier$copySpawnEggEntityTag(ItemStack egg, PlayerEntity player, CallbackInfo ci) {
        CubeDropperTileEntity dropper = (CubeDropperTileEntity)(Object)this;
        CubeDropperConfiguration.setOutputCount(dropper, this.glacier$preservedOutputCount);
        CompoundNBT root = egg.getTag();
        if (root == null || !root.contains(CubeTimerConfig.ENTITY_TAG, 10)) return;
        CubeDropperConfiguration.mergeItemEntityTag(
                dropper, root.getCompound(CubeTimerConfig.ENTITY_TAG));
    }
}
