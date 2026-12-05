package net.portalmod.mixin.glacier;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.AntlineOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

/** Prevents PortalMod antline outputs from recursively updating themselves forever without suppressing valid same-block state changes. */
@Mixin(value = AntlineOutput.class, remap = false)
public abstract class AntlineOutputOnPlaceStackOverflowMixin {
    private static final ThreadLocal<Set<BlockPos>> GLACIER_ACTIVE_OUTPUT_ONPLACE_POSITIONS =
            ThreadLocal.withInitial(HashSet::new);

    @Inject(method = {"onPlace", "func_220082_b"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$guardReentrantOutputOnPlace(BlockState state, World world, BlockPos pos,
                                                     BlockState oldState, boolean moving,
                                                     CallbackInfo ci) {
        if (!glacier$isSameBlockServerOutputUpdate(state, world, pos, oldState)) {
            return;
        }

        BlockPos key = pos.immutable();
        Set<BlockPos> activePositions = GLACIER_ACTIVE_OUTPUT_ONPLACE_POSITIONS.get();

        if (activePositions.contains(key)) {
            ci.cancel();
            return;
        }

        activePositions.add(key);
    }

    @Inject(method = {"onPlace", "func_220082_b"}, at = @At("RETURN"), require = 0)
    private void glacier$clearReentrantOutputOnPlaceGuard(BlockState state, World world, BlockPos pos,
                                                          BlockState oldState, boolean moving,
                                                          CallbackInfo ci) {
        if (!glacier$isSameBlockServerOutputUpdate(state, world, pos, oldState)) {
            return;
        }

        Set<BlockPos> activePositions = GLACIER_ACTIVE_OUTPUT_ONPLACE_POSITIONS.get();
        activePositions.remove(pos.immutable());

        if (activePositions.isEmpty()) {
            GLACIER_ACTIVE_OUTPUT_ONPLACE_POSITIONS.remove();
        }
    }

    private boolean glacier$isSameBlockServerOutputUpdate(BlockState state, World world, BlockPos pos, BlockState oldState) {
        return world != null
                && !world.isClientSide
                && pos != null
                && state != null
                && oldState != null
                && oldState.getBlock() == state.getBlock();
    }
}
