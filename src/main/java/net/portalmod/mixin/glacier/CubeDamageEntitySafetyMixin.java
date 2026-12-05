package net.portalmod.mixin.glacier;

import net.glacier.common.CubeImpactDamageState;
import net.glacier.init.GameRuleInit;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.DamageSource;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Final enforcement point for Glacier's doCubeDamage gamerule. */
@Mixin(LivingEntity.class)
public abstract class CubeDamageEntitySafetyMixin {
    @Inject(method = "hurt(Lnet/minecraft/util/DamageSource;F)Z", at = @At("HEAD"), cancellable = true)
    private void glacier$cancelCubeDamageWhenDisabled(DamageSource source, float amount,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (source == null || !(source.getEntity() instanceof Cube)) {
            return;
        }

        Cube cube = (Cube) source.getEntity();
        if (cube.level != null && !cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_DAMAGE)) {
            cir.setReturnValue(false);
            return;
        }

        if (cube.level != null
                && !cube.level.isClientSide
                && cube instanceof CubeImpactDamageState
                && !((CubeImpactDamageState)cube).glacier$tryBeginCubeImpact((LivingEntity)(Object)this)) {
            cir.setReturnValue(false);
        }
    }
}
