package net.portalmod.mixin.glacier;

import net.glacier.util.ManagedWaterlogging;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Explicit legacy blockstate migration guard for managed waterloggable devices. */
@Mixin(NBTUtil.class)
public abstract class ManagedWaterloggedLegacyStateMixin {
    @Inject(method = "readBlockState", at = @At("RETURN"), cancellable = true)
    private static void glacier$legacyManagedBlocksDefaultDry(CompoundNBT tag,
                                                               CallbackInfoReturnable<BlockState> cir) {
        BlockState state = cir.getReturnValue();
        if (state == null
                || !ManagedWaterlogging.isManaged(state.getBlock())
                || !state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            return;
        }

        // An explicit saved value is main.
        if (tag.contains("Properties", 10)
                && tag.getCompound("Properties").contains("waterlogged", 8)) {
            return;
        }

        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            cir.setReturnValue(state.setValue(BlockStateProperties.WATERLOGGED, false));
        }
    }
}
