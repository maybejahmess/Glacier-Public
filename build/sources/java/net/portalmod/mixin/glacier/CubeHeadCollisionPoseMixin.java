package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.GameRuleInit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.mixins.accessors.EntityAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Implements cubeHeadCollision without filtering an interface collision stream. */
@Mixin(value = Entity.class, priority = 500)
public abstract class CubeHeadCollisionPoseMixin {
    @Inject(
            method = "canEnterPose(Lnet/minecraft/entity/Pose;)Z",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void glacier$allowStandingUnderHeadCube(
            Pose requestedPose,
            CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity)(Object)this;
        if (Boolean.TRUE.equals(cir.getReturnValue())
                || !(self instanceof PlayerEntity)
                || requestedPose != Pose.STANDING
                || self.level == null
                || !self.level.getGameRules().getBoolean(GameRuleInit.CUBE_HEAD_COLLISION)) {
            return;
        }

        PlayerEntity player = (PlayerEntity)self;
        AxisAlignedBB standingBox = ((EntityAccessor)player).pmGetBoundingBoxForPose(Pose.STANDING);
        if (standingBox == null
                || player.level.getBlockCollisions(player, standingBox, (state, pos) -> true)
                .findAny()
                .isPresent()) {
            return;
        }

        List<Entity> candidates = player.level.getEntities(
                player,
                standingBox.inflate(1.0E-7D),
                entity -> entity != null
                        && entity.isAlive()
                        && entity.getBoundingBox().intersects(standingBox)
                        && (entity.canCollideWith(player) || player.canCollideWith(entity))
        );

        boolean foundHeadCube = false;
        for (Entity candidate : candidates) {
            if (!(candidate instanceof Cube)
                    || !ModelCubeCollisionResolver.isCubeHeadPoseCollisionCandidate(
                    player,
                    candidate,
                    standingBox)) {
                return;
            }
            foundHeadCube = true;
        }

        if (foundHeadCube) {
            cir.setReturnValue(true);
        }
    }
}
