package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.collision.ModelCubeCollisionStreamFilter;
import net.glacier.compat.GravityModCompat;
import net.glacier.common.CubeHoldDistanceContext;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalCollisionContext;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;
import java.util.stream.Stream;

/** Owns Glacier's exact model-profile movement without allowing PortalMod's broad entity AABB to become a second physical Cube body. */
@Mixin(value = Entity.class, priority = 3000)
public abstract class ModelCubeMovementClipMixin {
    @Unique
    private Vector3d glacier$modelCollisionRequested = Vector3d.ZERO;

    @Unique
    private Vector3d glacier$modelCollisionClipped = Vector3d.ZERO;

    /**
     * Movement entering Glacier's own collision pass. This is deliberately captured
     * at Entity#collide HEAD, AFTER PortalMod has already transformed a portal move.
     * Comparing against the move-HEAD request is invalid because portal traversal can
     * rotate that vector without any collision having occurred.
     */
    @Unique
    private Vector3d glacier$modelCollisionResponseBaseline = Vector3d.ZERO;

    @Unique
    private boolean glacier$modelCollisionMoveActive;

    @Unique
    private boolean glacier$portalHeldCubeMove;

    /** Record the true request, but do not clip yet. */
    @ModifyVariable(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Vector3d glacier$beginModelCollisionMovement(Vector3d movement) {
        Entity self = (Entity)(Object)this;

        this.glacier$portalHeldCubeMove = self instanceof Cube
                && CubeHoldDistanceContext.isExpectedHeldMove((Cube)self);
        if (this.glacier$portalHeldCubeMove) {
            movement = CubeHoldDistanceContext.consumeHeldMovement((Cube)self, movement);
        }

        this.glacier$modelCollisionRequested = movement == null ? Vector3d.ZERO : movement;
        this.glacier$modelCollisionClipped = this.glacier$modelCollisionRequested;
        this.glacier$modelCollisionResponseBaseline = this.glacier$modelCollisionRequested;

        ModelCubeCollisionResolver.beginModelMovement(
                self,
                this.glacier$modelCollisionRequested
        );

        this.glacier$modelCollisionMoveActive = self instanceof Cube
                && ModelCubeCollisionResolver.usesExclusiveCubeMovement(
                (Cube)self,
                this.glacier$modelCollisionRequested
        );
        return movement;
    }

    /** Calculate exact model collision only after Gravity Mod's move-HEAD AABB reshape. */
    @ModifyVariable(
            method = "collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            require = 0
    )
    private Vector3d glacier$clipAfterGravityAabbReshape(Vector3d movement) {
        Entity self = (Entity)(Object)this;

        /* A Cube whose own gravity is not DOWN must stay completely inside PortalMod/Gravity Mod's original collision path. */
        if (self instanceof Cube
                && !ModelCubeCollisionProfiles.usesModelCollision(self)) {
            Vector3d untouched = this.glacier$portalHeldCubeMove
                    ? this.glacier$modelCollisionRequested
                    : movement == null ? Vector3d.ZERO : movement;
            this.glacier$modelCollisionResponseBaseline = untouched;
            ClipbrushZoneManager.beginPassageMovement(self, untouched);
            Vector3d clipbrushClipped = ClipbrushZoneManager.clipMovement(self, untouched);
            this.glacier$modelCollisionClipped = clipbrushClipped;
            return clipbrushClipped;
        }

        /* The held-Cube vector has already been centred at Entity#move HEAD. */
        Vector3d effective = this.glacier$portalHeldCubeMove
                ? this.glacier$modelCollisionRequested
                : GravityModCompat.isNonDownGravity(self)
                    ? GravityModCompat.getEffectiveMoveDelta(self, movement)
                    : movement;
        if (effective == null) {
            effective = Vector3d.ZERO;
        }

        // CRITICAL: PortalMod's EntityMixin calls teleportEntity(...) before collide().
        // A portal can rotate the requested vector here. That rotation is NOT collision
        // loss, so Glacier's response must compare the post-PortalMod vector entering
        // this pass against the vector leaving this pass.
        this.glacier$modelCollisionResponseBaseline = effective;

        // Claim a legal inside->outside Clipbrush Exit at collide HEAD.
        ClipbrushZoneManager.beginPassageMovement(self, effective);

        Vector3d clipped = effective;
        if (self instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity)self;
            if (!PortalModNativeMomentumGuard.isProtected(player)) {
                clipped = ModelCubeCollisionResolver.clipPlayerMovement(
                        player,
                        effective
                );
            }
        } else if (self instanceof Cube
                && ModelCubeCollisionProfiles.usesModelCollision(self)
                && !CubeLockdown.hasNoEntityCollision(self)) {
            clipped = ModelCubeCollisionResolver.clipCubeMovement(
                    (Cube)self,
                    effective
            );
        }

        if (clipped == null) {
            clipped = effective;
        }

        // Clipbrush Zones are virtual Trigger-style boundary walls.
        clipped = ClipbrushZoneManager.clipMovement(self, clipped);

        this.glacier$modelCollisionClipped = clipped;
        ModelCubeCollisionResolver.recordPreClippedMovement(self, clipped);

        if (GravityModCompat.isNonDownGravity(self)) {
            GravityModCompat.setBackedOffMoveDelta(self, clipped);
        }
        return clipped;
    }

    /** Moving Cubes cannot be represented by Minecraft's own broad moving AABB. */
    @Inject(
            method = "collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void glacier$useModelCollisionForMovingCube(
            Vector3d movement,
            CallbackInfoReturnable<Vector3d> cir) {
        Entity self = (Entity)(Object)this;
        if (!(self instanceof Cube)
                || !this.glacier$modelCollisionMoveActive
                || !ModelCubeCollisionProfiles.usesModelCollision(self)
                || CubeLockdown.hasNoEntityCollision(self)) {
            return;
        }

        /* Return the vector Glacier actually owns, not collide()'s incoming parameter. */
        Vector3d ownedMovement = this.glacier$modelCollisionClipped == null
                ? movement == null ? Vector3d.ZERO : movement
                : this.glacier$modelCollisionClipped;
        if (GravityModCompat.isNonDownGravity(self)) {
            GravityModCompat.setAllowedMoveDelta(self, ownedMovement);
        }

        /* PortalModCubeCollisionShapeFilterMixin opens a DOWN-gravity collision query scope at Entity#collide HEAD and normally closes it at RETURN. */
        PortalCollisionContext.exit(self);
        cir.setReturnValue(ownedMovement);
    }

    /** Gravity Mod's non-DOWN Entity#collide calls World#getEntityCollisions. */
    @Redirect(
            method = "collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getEntityCollisions(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"
            ),
            require = 0
    )
    private Stream<VoxelShape> glacier$filterModelCubeBroadAabbs(
            World level,
            Entity movingEntity,
            AxisAlignedBB queryBox,
            Predicate<Entity> predicate) {
        Stream<VoxelShape> original = level.getEntityCollisions(
                movingEntity,
                queryBox,
                predicate
        );
        return ModelCubeCollisionStreamFilter.filter(
                level,
                movingEntity,
                queryBox,
                predicate,
                original
        );
    }

    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("RETURN")
    )
    private void glacier$finishModelCollisionMovement(MoverType moverType,
                                                       Vector3d movement,
                                                       CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        ModelCubeCollisionResolver.finishClippedMovement(
                self,
                this.glacier$modelCollisionResponseBaseline,
                this.glacier$modelCollisionClipped
        );
        ModelCubeCollisionResolver.endModelMovement(self);
        ClipbrushZoneManager.endPassageMovement(self);
        if (this.glacier$portalHeldCubeMove && self instanceof Cube && self.isPassenger()) {
            /* PortalMod rewrites held old/current positions around this move. */
            ModelCubeCollisionResolver.resolveHeldCubeAfterRideTick((Cube)self);
            /* Keep Minecraft's complete previous-to-current render history. */
            CubeHoldDistanceContext.markHeldMoveFinished((Cube)self);
        }

        this.glacier$modelCollisionRequested = Vector3d.ZERO;
        this.glacier$modelCollisionClipped = Vector3d.ZERO;
        this.glacier$modelCollisionResponseBaseline = Vector3d.ZERO;
        this.glacier$modelCollisionMoveActive = false;
        this.glacier$portalHeldCubeMove = false;
    }
}
