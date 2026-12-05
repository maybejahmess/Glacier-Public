package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.util.math.RayTraceResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** Gives normal Minecraft projectiles the same virtual Clipbrush wall that players/cubes receive through Entity#collide. */
@Mixin(ProjectileHelper.class)
public abstract class ClipbrushProjectileTraceMixin {
    @Inject(
            method = "getHitResult(Lnet/minecraft/entity/Entity;Ljava/util/function/Predicate;)Lnet/minecraft/util/math/RayTraceResult;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void glacier$clipbrushProjectileRay(Entity projectile,
                                                        Predicate<Entity> canHitEntity,
                                                        CallbackInfoReturnable<RayTraceResult> cir) {
        cir.setReturnValue(ClipbrushZoneManager.applyProjectileBlocking(projectile, cir.getReturnValue()));
    }
}
