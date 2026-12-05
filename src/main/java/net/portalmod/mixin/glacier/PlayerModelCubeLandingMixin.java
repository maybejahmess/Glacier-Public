package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes every exact OBB face under the player's gravity-relative feet a stable standable surface. */
@Mixin(PlayerEntity.class)
public abstract class PlayerModelCubeLandingMixin {
    @Inject(method = "tick", at = @At("TAIL"), require = 1)
    private void glacier$stabilizeExactModelCubeSupport(CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        Cube support = ModelCubeCollisionResolver.findSupportingModelCube(player, 0.085D);
        if (support == null) return;

        // Gravity Mod/vanilla can clear onGround because the Cube entity's broad AABB is
        // intentionally suppressed. The real OBB contact is the ground truth instead.
        player.setOnGround(true);
        player.fallDistance = 0.0F;

        // Remove only velocity INTO the support plane. Keep tangential movement so walking
        // across any rotated model face is smooth instead of the old push/stop/push sputter.
        Vector3d localVelocity = GravityModCompat.worldToLocal(player, player.getDeltaMovement());
        if (localVelocity.y < 0.0D) {
            player.setDeltaMovement(GravityModCompat.localToWorld(
                    player, new Vector3d(localVelocity.x, 0.0D, localVelocity.z)));
        }
    }
}
