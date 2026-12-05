package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.ModifiableAttributeInstance;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * Removes vanilla airborne drag while a LivingEntity overlaps a Clipbrush boundary configured
 * with "No Air Resistance".
 *
 * This intentionally does NOT mean zero gravity.  Vanilla's normal travel path first computes the
 * post-input/post-gravity velocity in {@code vector3d5}/{@code d2}, then applies the final air/ground
 * damping when it calls setDeltaMovement.  PortalMod's own cancel-drag hook only restores the
 * vertical pre-0.98 value; it deliberately leaves X/Z multiplied by f4.  Glacier needs the stronger
 * mapper-facing behavior: preserve forward momentum in air AND preserve falling momentum from
 * per-tick drag while gravity continues to accelerate the entity.
 *
 * Ground friction is retained and fluids are left alone.  Priority 900 makes this callback run
 * after PortalMod's default-priority LivingEntity travel injections at the same bytecode location,
 * so Glacier's explicit Clipbrush option is the final owner of this one velocity write.
 */
@Mixin(value = LivingEntity.class, priority = 900)
public abstract class ClipbrushAirResistanceMixin {
    @Inject(
            method = "travel(Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/LivingEntity;setDeltaMovement(DDD)V",
                    ordinal = 2,
                    shift = At.Shift.AFTER
            ),
            locals = LocalCapture.CAPTURE_FAILHARD,
            require = 1
    )
    private void glacier$removeClipbrushAirDrag(Vector3d travelVector, CallbackInfo ci,
                                                 double gravityAmount,
                                                 ModifiableAttributeInstance gravityAttribute,
                                                 boolean falling,
                                                 FluidState fluidState,
                                                 BlockPos blockPos,
                                                 float movementFriction,
                                                 float dragMultiplier,
                                                 Vector3d preDragMotion,
                                                 double gravityAdjustedY) {
        LivingEntity self = (LivingEntity)(Object)this;
        if (!ClipbrushZoneManager.removesAirResistance(self)) return;

        // "No Air Resistance" is not "No Fluid Resistance".  Water/lava keep their own travel
        // model, and ground contact keeps vanilla block/slipperiness friction.
        if (fluidState != null && !fluidState.isEmpty()) return;

        Vector3d current = self.getDeltaMovement();
        double x = self.isOnGround() ? current.x : preDragMotion.x;
        double z = self.isOnGround() ? current.z : preDragMotion.z;

        // gravityAdjustedY is the vanilla vertical speed after gravity but before the normal
        // 0.98 air-drag multiplier.  Using it preserves/increases fall momentum instead of
        // cancelling gravity or freezing the Y component.
        self.setDeltaMovement(x, gravityAdjustedY, z);
    }
}
