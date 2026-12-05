package net.portalmod.mixin.glacier;

import net.glacier.util.LinkageIndicatorHelper;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.world.World;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives PortalMod's original Fizzler Glacier linkage-indicator routing without
 * replacing/cancelling PortalMod's normal tick path.
 *
 * Keeping this at TAIL is intentional: other addons (for example ApertureProps
 * cable-box control) patch PortalMod's own antline activation path.  Glacier's
 * old HEAD+cancellable implementation rebuilt that entire decision tree and
 * cancelled tick(), preventing those third-party hooks from ever running.
 */
@Mixin(FizzlerEmitterTileEntity.class)
public abstract class FizzlerEmitterLinkedIndicatorMixin {

    /**
     * Treat Linkage power as one more power requirement, not as an owner/override.
     *
     * PortalMod's normal indicators (and third-party controllers such as cable boxes)
     * remain free to turn the fizzler OFF even when the Linkage input is powered.
     * When the Linkage input itself is unpowered, however, an ON request is rejected
     * before setActive can mutate the field/play its sound.  This preserves the normal
     * all-indicators-must-be-powered behavior without reintroducing the v434/v436
     * on/off sound loop.
     */
    @Inject(
            method = "setActive(ZILnet/minecraft/util/Direction;Lnet/minecraft/util/Direction;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private void glacier$rejectConflictingLinkedState(boolean requestedActive, int distance,
                                                       Direction facing, Direction up, CallbackInfo ci) {
        FizzlerEmitterTileEntity self = (FizzlerEmitterTileEntity) (Object) this;
        World world = self.getLevel();
        if (world == null) return;

        Boolean linkedDesired = LinkageIndicatorHelper.getLinkedDesiredActive(world, self);
        if (Boolean.FALSE.equals(linkedDesired) && requestedActive) {
            ci.cancel();
        }
    }

    @Inject(
            method = {"tick()V", "func_73660_a()V"},
            at = @At("TAIL"),
            require = 1,
            remap = false
    )
    private void glacier$applyLinkedIndicatorOverride(CallbackInfo ci) {
        FizzlerEmitterTileEntity self = (FizzlerEmitterTileEntity) (Object) this;
        World world = self.getLevel();
        if (world == null) return;

        BlockState state = self.getBlockState();
        if (!(state.getBlock() instanceof FizzlerEmitterBlock)) return;

        // No Glacier linkage input: leave PortalMod and any addon patches fully
        // in control of this tick.  A powered linkage input is also non-overriding:
        // native/third-party indicators may still keep the fizzler off.
        Boolean linkedDesired = LinkageIndicatorHelper.getLinkedDesiredActive(world, self);
        if (!Boolean.FALSE.equals(linkedDesired)) return;

        Direction facing = state.getValue(FizzlerEmitterBlock.FACING);
        Direction up = ((FizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = self.distanceToOtherSide(facing, up);
        if (distance <= 0) return;

        // Linkage is an additional AND-gate.  If it is unpowered the fizzler must
        // be off; if it is powered, whatever PortalMod/other indicators decided
        // remains untouched.
        boolean active = self.getBlockState().getValue(FizzlerEmitterBlock.ACTIVE);
        if (active) {
            self.setActive(false, distance, facing, up);
        }
    }
}
