package net.portalmod.mixin.glacier;

import net.glacier.GlacierConfig;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.math.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Preserves Glacier's established PortalMod cube-drop fix. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementDropStabilizeMixin {
    @Unique private boolean glacier$wasDroppedFromPlayer;
    @Unique private PlayerEntity glacier$dropHolder;
    @Unique private boolean glacier$lockDroppedYaw;
    @Unique private double glacier$dropX;
    @Unique private double glacier$dropY;
    @Unique private double glacier$dropZ;
    @Unique private float glacier$dropYaw;
    @Unique private float glacier$dropPitch;
    @Unique private Vector3d glacier$dropMomentum = Vector3d.ZERO;

    @Inject(method = {"stopRiding", "func_184210_p"}, at = @At("HEAD"), require = 0)
    private void glacier$captureCubeDropState(CallbackInfo ci) {
        TestElementEntity self = (TestElementEntity)(Object)this;
        Entity vehicle = self.getVehicle();
        this.glacier$dropHolder = vehicle instanceof PlayerEntity
                ? (PlayerEntity)vehicle
                : null;

        if (!GlacierConfig.portalModCubeDropFixesEnabled()) {
            this.glacier$wasDroppedFromPlayer = false;
            this.glacier$lockDroppedYaw = false;
            return;
        }

        this.glacier$wasDroppedFromPlayer = this.glacier$dropHolder != null;
        if (!this.glacier$wasDroppedFromPlayer) {
            return;
        }

        this.glacier$dropX = self.getX();
        this.glacier$dropY = self.getY();
        this.glacier$dropZ = self.getZ();
        // Do NOT capture velocity here. TestElementEntity#rideTick zeros held-cube
        // velocity every tick, while TestElementEntity#stopRiding computes the real
        // release/throw momentum later in the original method. Capturing here was the
        // reason dropping a cube killed every toss.
        this.glacier$dropMomentum = Vector3d.ZERO;

        /* Keep the actual carried orientation. */
        this.glacier$dropYaw = Float.isFinite(self.yBodyRot) ? self.yBodyRot : self.yRot;
        this.glacier$dropPitch = self.xRot;
    }

    @Inject(method = {"stopRiding", "func_184210_p"}, at = @At("TAIL"), require = 0)
    private void glacier$stabilizeCubeAfterPlayerDrop(CallbackInfo ci) {
        TestElementEntity self = (TestElementEntity)(Object)this;
        PlayerEntity dropHolder = this.glacier$dropHolder;
        this.glacier$dropHolder = null;

        /* doCubeHopping is independent of the optional drop-stabilization config. */
        if (self instanceof Cube && dropHolder != null) {
            ModelCubeCollisionResolver.registerRecentPlayerDrop((Cube)self, dropHolder);
        }

        if (!GlacierConfig.portalModCubeDropFixesEnabled()) {
            this.glacier$wasDroppedFromPlayer = false;
            this.glacier$lockDroppedYaw = false;
            return;
        }

        if (!this.glacier$wasDroppedFromPlayer) {
            return;
        }
        this.glacier$wasDroppedFromPlayer = false;

        // The original stopRiding has now computed the actual release momentum from
        // carried position history. Preserve that result before touching position state.
        this.glacier$dropMomentum = self.getDeltaMovement();

        /* Preserve the original Glacier drop fix exactly: restore release position/history so PortalMod's stopRiding kick cannot shove the Cube. */
        self.setPos(this.glacier$dropX, this.glacier$dropY, this.glacier$dropZ);
        self.xo = this.glacier$dropX;
        self.yo = this.glacier$dropY;
        self.zo = this.glacier$dropZ;
        self.xOld = this.glacier$dropX;
        self.yOld = this.glacier$dropY;
        self.zOld = this.glacier$dropZ;
        self.serverOldPos = new Vec3(this.glacier$dropX, this.glacier$dropY, this.glacier$dropZ);

        /* Restore the real release/throw momentum instead of zeroing it. */
        self.setDeltaMovement(this.glacier$dropMomentum == null ? Vector3d.ZERO : this.glacier$dropMomentum);

        this.glacier$lockDroppedYaw = !(self instanceof Cube && IcePickConfig.isZeroGravity(self));
        if (this.glacier$lockDroppedYaw) {
            glacier$applyDropYawLock(self);
        }
        self.hasImpulse = true;
    }

    @Inject(method = {"tick", "func_70071_h_"}, at = @At("HEAD"), require = 0)
    private void glacier$keepDroppedYawStableHead(CallbackInfo ci) {
        glacier$keepDroppedYawStable();
    }

    @Inject(method = {"tick", "func_70071_h_"}, at = @At("TAIL"), require = 0)
    private void glacier$keepDroppedYawStableTail(CallbackInfo ci) {
        glacier$keepDroppedYawStable();
    }

    @Unique
    private void glacier$keepDroppedYawStable() {
        if (!GlacierConfig.portalModCubeDropFixesEnabled()) {
            this.glacier$wasDroppedFromPlayer = false;
            this.glacier$dropHolder = null;
            this.glacier$lockDroppedYaw = false;
            return;
        }

        if (!this.glacier$lockDroppedYaw) {
            return;
        }

        TestElementEntity self = (TestElementEntity)(Object)this;
        if (self instanceof Cube && IcePickConfig.isZeroGravity(self)) {
            this.glacier$lockDroppedYaw = false;
            return;
        }
        if (self.isPassenger()) {
            this.glacier$lockDroppedYaw = false;
            return;
        }

        /* Unlock on real movement tangent to the Cube's own gravity plane. */
        Vector3d localMovement = GravityModCompat.worldToLocal(self, self.getDeltaMovement());
        double tangentSpeedSqr = localMovement.x * localMovement.x
                + localMovement.z * localMovement.z;
        if (tangentSpeedSqr > 1.0E-4D) {
            this.glacier$lockDroppedYaw = false;
            return;
        }

        glacier$applyDropYawLock(self);
    }

    @Unique
    private void glacier$applyDropYawLock(TestElementEntity self) {
        self.yRot = this.glacier$dropYaw;
        self.yRotO = this.glacier$dropYaw;
        self.yBodyRot = this.glacier$dropYaw;
        self.yBodyRotO = this.glacier$dropYaw;
        self.yHeadRot = this.glacier$dropYaw;
        self.yHeadRotO = this.glacier$dropYaw;

        self.xRot = this.glacier$dropPitch;
        self.xRotO = this.glacier$dropPitch;
    }
}
