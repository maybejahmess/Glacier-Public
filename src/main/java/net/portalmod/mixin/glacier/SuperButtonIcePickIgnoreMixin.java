package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.function.Predicate;

/** Removes Cubes that ignore Buttons from PortalMod's Super Button trigger query. */
@Mixin(targets = "net.portalmod.common.sorted.button.SuperButtonBlock", remap = false)
public abstract class SuperButtonIcePickIgnoreMixin {
    @Unique private static final double glacier$modelButtonQueryMargin = 8.0D;
    @Unique private static final double glacier$modelButtonContactTolerance = 0.025D;
    @Redirect(
            method = "isBeingPressed(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/List;",
                    remap = true
            ),
            require = 1,
            remap = false
    )
    private <T extends Entity> List<T> glacier$filterIgnoredButtonPressers(
            World world,
            Class<? extends T> entityClass,
            AxisAlignedBB trigger,
            Predicate<? super T> originalPredicate) {
        AxisAlignedBB broadQuery = trigger.inflate(glacier$modelButtonQueryMargin);
        Predicate<T> filtered = entity -> {
            if (!originalPredicate.test(entity) || IcePickConfig.ignoresButtons(entity)) {
                return false;
            }
            if (entity instanceof Cube) {
                return ModelCubeCollisionResolver.isPhysicalBodyTouching(
                        (Cube)entity, trigger, glacier$modelButtonContactTolerance);
            }
            return entity.getBoundingBox().intersects(trigger);
        };
        return world.getEntitiesOfClass(entityClass, broadQuery, filtered);
    }
}
