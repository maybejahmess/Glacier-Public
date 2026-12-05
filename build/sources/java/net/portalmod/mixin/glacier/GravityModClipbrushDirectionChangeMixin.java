package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection;

/** Keeps Gravity Mod's direction-change pivot/unstick from crossing a virtual Clipbrush Block Players face. */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.capability.GravityAPI", remap = false)
public abstract class GravityModClipbrushDirectionChangeMixin {
    @Dynamic("Gravity Mod GravityAPI#unstick")
    @Inject(
            method = "unstick(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Luk/co/mysterymayhem/gravitymod/api/EnumGravityDirection;)V",
            at = @At("RETURN"),
            require = 1,
            remap = false
    )
    private static void glacier$keepDirectionChangeOnClipbrushSide(Entity entity,
                                                                   AxisAlignedBB oldBox,
                                                                   EnumGravityDirection newDirection,
                                                                   CallbackInfo ci) {
        ClipbrushZoneManager.resolveGravityChangeCollision(entity, oldBox);
    }
}
