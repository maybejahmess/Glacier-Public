package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps arrows/tridents embedded against a virtual Clipbrush face. */
@Mixin(AbstractArrowEntity.class)
public abstract class ClipbrushArrowBoundaryMixin {
    @Shadow protected boolean inGround;

    /** AbstractArrowEntity does not use ProjectileHelper#getHitResult for its block trace. */
    @Redirect(
            method = "tick()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;clip(Lnet/minecraft/util/math/RayTraceContext;)Lnet/minecraft/util/math/BlockRayTraceResult;"
            ),
            require = 1
    )
    private BlockRayTraceResult glacier$clipArrowRayAgainstClipbrush(World world, RayTraceContext context) {
        BlockRayTraceResult vanilla = world.clip(context);
        return ClipbrushZoneManager.applyArrowProjectileBlocking((AbstractArrowEntity)(Object)this, vanilla);
    }

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void glacier$holdArrowAtClipbrush(CallbackInfo ci) {
        AbstractArrowEntity self = (AbstractArrowEntity)(Object)this;
        if (ClipbrushZoneManager.holdArrowAtProjectileBoundary(self)) {
            this.inGround = true;
        }
    }

    @Inject(method = "tick()V", at = @At("TAIL"), require = 0)
    private void glacier$restoreArrowToClipbrushAfterTick(CallbackInfo ci) {
        AbstractArrowEntity self = (AbstractArrowEntity)(Object)this;
        if (ClipbrushZoneManager.holdArrowAtProjectileBoundary(self)) {
            this.inGround = true;
        }
    }

    @Inject(method = "shouldFall()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$keepVirtualArrowEmbedded(CallbackInfoReturnable<Boolean> cir) {
        if (ClipbrushZoneManager.isArrowStoppedByProjectileBoundary((AbstractArrowEntity)(Object)this)) {
            cir.setReturnValue(false);
        }
    }
}
