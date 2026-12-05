package net.portalmod.mixin.glacier;

import net.glacier.util.IcePickConfig;
import net.minecraft.entity.LivingEntity;
import net.portalmod.common.sorted.gel.PropulsionGelBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents orange gel from accelerating Cubes configured to ignore Gels. */
@Mixin(value = PropulsionGelBlock.class, remap = false)
public abstract class PropulsionGelIcePickIgnoreMixin {
    @Inject(
            method = "onPreTick(Lnet/minecraft/entity/LivingEntity;)V",
            at = @At("HEAD"), cancellable = true, require = 1, remap = false
    )
    private static void glacier$ignorePropulsionGel(LivingEntity entity, CallbackInfo ci) {
        if (!IcePickConfig.ignoresGels(entity)) return;
        PropulsionGelBlock.removeGelSpeedBoost(entity);
        PropulsionGelBlock.removeBounceSpeedBoost(entity);
        ci.cancel();
    }
}
