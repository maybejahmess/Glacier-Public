package net.portalmod.mixin.glacier;

import net.glacier.init.GameRuleInit;
import net.minecraft.util.CombatTracker;
import net.minecraft.util.DamageSource;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents phantom combat-tracker entries when doCubeDamage is disabled. */
@Mixin(CombatTracker.class)
public abstract class CubeDamageCombatTrackerSafetyMixin {
    @Inject(method = "recordDamage(Lnet/minecraft/util/DamageSource;FF)V", at = @At("HEAD"), cancellable = true)
    private void glacier$cancelCubeCombatEntryWhenDisabled(DamageSource source, float healthBeforeDamage,
                                                            float amount, CallbackInfo ci) {
        if (source == null || !(source.getEntity() instanceof Cube)) {
            return;
        }

        Cube cube = (Cube) source.getEntity();
        if (cube.level != null && !cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_DAMAGE)) {
            ci.cancel();
        }
    }
}
