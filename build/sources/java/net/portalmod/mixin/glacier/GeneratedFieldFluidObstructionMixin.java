package net.portalmod.mixin.glacier;

import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes water/lava a hard obstruction for the complete PortalMod/Glacier generated-field family. */
@Pseudo
@Mixin(targets = {
        "net.portalmod.common.sorted.fizzler.FizzlerEmitterTileEntity",
        "net.portalmod.common.sorted.mss.MoralitySensorEmitterTileEntity",
        "net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterTileEntity",
        "net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterTileEntity",
        "net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerEmitterTileEntity",
        "net.portalmod.common.sorted.deathfizzler.DeathFizzlerEmitterTileEntity",
        "net.portalmod.common.sorted.darkfizzler.DarkFizzlerEmitterTileEntity",
        "net.portalmod.common.sorted.copycube.CopyCubeResetEmitterTileEntity",
        "net.portalmod.common.sorted.closedsolidfield.ClosedSolidFieldEmitterTileEntity",
        "net.portalmod.common.sorted.compressedsmokefield.CompressedSmokeFieldEmitterTileEntity",
        "net.portalmod.common.sorted.forcedeflectionfield.ForceDeflectionFieldEmitterTileEntity",
        "net.portalmod.common.sorted.laserfield.LaserFieldEmitterTileEntity",
        "net.portalmod.common.sorted.lightdisruptionfield.LightDisruptionFieldEmitterTileEntity",
        "net.portalmod.common.sorted.matterinquisitionfield.MatterInquisitionFieldEmitterTileEntity",
        "net.portalmod.common.sorted.physicsrepulsionfield.PhysicsRepulsionFieldEmitterTileEntity",
        "net.portalmod.common.sorted.refractivesmokescreenfield.RefractiveSmokescreenFieldEmitterTileEntity"
}, remap = false)
public abstract class GeneratedFieldFluidObstructionMixin {
    @Inject(
            method = "isBlockingField(Lnet/minecraft/block/BlockState;Lnet/minecraft/util/Direction;Z)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private void glacier$fluidAlwaysBlocksGeneratedField(BlockState state, Direction direction, boolean upper,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (state != null && !state.getFluidState().isEmpty()) {
            cir.setReturnValue(true);
        }
    }
}
