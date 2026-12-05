package net.portalmod.mixin.glacier;

import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.goo.GooBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents PortalMod goo damage only for Cubes explicitly configured to ignore goo. */
@Mixin(value = GooBlock.class, remap = false)
public abstract class TestElementGooIcePickIgnoreMixin {
    @Inject(method = "addGooDamage(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true, require = 1)
    private static void glacier$ignoreGooDamage(Entity entity, CallbackInfo ci) {
        if (IcePickConfig.ignoresGoo(entity)) {
            entity.fallDistance = 0.0F;
            ci.cancel();
        }
    }
}
