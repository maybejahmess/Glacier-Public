package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalCollisionContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes a collision-tagged Cube physically absent only while another entity is resolving its DOWN-gravity movement collision. */
@Mixin(Entity.class)
public abstract class CollisionTaggedCubeBoundingBoxMixin {
    @Inject(
            method = "getBoundingBox()Lnet/minecraft/util/math/AxisAlignedBB;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$hideCollisionTaggedCubeOnlyFromMovementSolver(
            CallbackInfoReturnable<AxisAlignedBB> cir) {
        Entity self = (Entity)(Object)this;
        if (!(self instanceof Cube) || !CubeLockdown.hasNoEntityCollision(self)) {
            return;
        }

        Entity movingEntity = PortalCollisionContext.currentEntity();
        if (!(movingEntity instanceof PlayerEntity)
                || movingEntity == self
                || movingEntity.level != self.level) {
            return;
        }

        Vector3d position = self.position();
        cir.setReturnValue(new AxisAlignedBB(
                position.x, position.y, position.z,
                position.x, position.y, position.z));
    }
}
