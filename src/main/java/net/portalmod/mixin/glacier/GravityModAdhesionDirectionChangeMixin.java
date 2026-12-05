package net.portalmod.mixin.glacier;

import net.glacier.event.AdhesionGelGravityHandler;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection;

/** Finalizes only Glacier-owned Adhesion pivots after Gravity Mod's own unstick. */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.capability.GravityAPI", remap = false)
public abstract class GravityModAdhesionDirectionChangeMixin {
    @Dynamic("Gravity Mod GravityAPI#unstick")
    @Inject(
            method = "unstick(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Luk/co/mysterymayhem/gravitymod/api/EnumGravityDirection;)V",
            at = @At("RETURN"),
            require = 1,
            remap = false
    )
    private static void glacier$finishAdhesionPivot(Entity entity,
                                                     AxisAlignedBB oldBox,
                                                     EnumGravityDirection newDirection,
                                                     CallbackInfo ci) {
        AdhesionGelGravityHandler.resolveGravityChangeDuringAdhesion(entity, oldBox);
    }
}
