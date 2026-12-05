package net.portalmod.mixin.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.gel.PropulsionGelBlock;
import net.portalmod.common.sorted.cube.glacier.GravityAwareCubeMotion;
import net.portalmod.common.sorted.cube.glacier.GlassCube;
import net.portalmod.common.sorted.cube.glacier.HoppingCube;
import net.portalmod.common.sorted.cube.glacier.BunnyCube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Gives any Living-tagged Cube a watched-aware, non-fleeing Hopping-Cube-style wander. */
@Mixin(Cube.class)
public abstract class CubeIcePickBehaviorMixin {
    @Unique private static final String GLACIER$LIVING_COOLDOWN = "GlacierIcePickLivingCooldown";
    @Unique private static final double GLACIER$PLAYER_SCAN_RADIUS = 18.0D;
    @Unique private static final double GLACIER$MAX_FOV_DOT = Math.cos(Math.toRadians(75.0D));
    @Unique private static final double GLACIER$SHATTER_FALL_SPEED = 0.68D;
    @Unique private boolean glacier$shatterCandidate;
    @Unique private boolean glacier$wasGroundedBeforeTick;
    @Unique private double glacier$fallSpeedBeforeTick;
    @Unique private Vector3d glacier$motionBeforeTick = Vector3d.ZERO;
    @Unique private boolean glacier$frictionlessCandidate;
    @Unique private Vector3d glacier$frictionlessMotionBeforeTick = Vector3d.ZERO;
    @Unique private Vector3d glacier$frictionlessCarryTangent = Vector3d.ZERO;
    @Unique private boolean glacier$frictionlessCarryValid;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void glacier$captureShatterableImpact(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        glacier$updatePropulsionGelFrictionless(cube);
        this.glacier$frictionlessCandidate = cube.isAlive()
                && IcePickConfig.isFrictionless(cube)
                && !CubeLockdown.isPositionLocked(cube)
                && !CubeLockdown.hasNoEntityCollision(cube)
                && !cube.isFizzling()
                && !cube.isPassenger();
        if (this.glacier$frictionlessCandidate) {
            /*
             * Gravity Mod's CubeRigidBody#step does not keep an independent linear velocity
             * between ticks: it starts each step with the movement vector handed in by the
             * surrounding LivingEntity/PortalMod movement path. That path can already have
             * applied ordinary drag before CubePhysics sees the cube. v413 accidentally removed
             * the only persistent tangent carry and v414 reset it every tick, so zeroing the
             * rigid solver's contact friction alone could never make the cube stay frictionless.
             *
             * Re-apply ONLY the remembered gravity-relative tangent before the next rigid step.
             * The current local Y is preserved verbatim, so Gravity Mod keeps complete ownership
             * of falling and restitution/bounce.
             */
            if (GravityModCompat.isCubePhysicsControlling(cube)
                    && this.glacier$frictionlessCarryValid
                    && !cube.horizontalCollision) {
                Vector3d currentLocal = GravityModCompat.worldToLocal(cube, cube.getDeltaMovement());
                Vector3d carryLocal = GravityModCompat.worldToLocal(cube, this.glacier$frictionlessCarryTangent);
                double currentTangentSqr = currentLocal.x * currentLocal.x + currentLocal.z * currentLocal.z;
                double carryTangentSqr = carryLocal.x * carryLocal.x + carryLocal.z * carryLocal.z;
                double alignment = currentLocal.x * carryLocal.x + currentLocal.z * carryLocal.z;
                boolean sameDirection = currentTangentSqr <= 1.0E-10D || alignment >= 0.0D;
                if (sameDirection && carryTangentSqr > 1.0E-8D
                        && currentTangentSqr + 1.0E-10D < carryTangentSqr * 0.9801D) {
                    Vector3d restored = new Vector3d(
                            carryLocal.x * 0.995D,
                            currentLocal.y,
                            carryLocal.z * 0.995D);
                    cube.setDeltaMovement(GravityModCompat.localToWorld(cube, restored));
                    cube.hasImpulse = true;
                }
            }
            this.glacier$frictionlessMotionBeforeTick = cube.getDeltaMovement();
        } else {
            this.glacier$frictionlessCarryValid = false;
            this.glacier$frictionlessCarryTangent = Vector3d.ZERO;
        }

        this.glacier$shatterCandidate = !cube.level.isClientSide
                && cube.isAlive()
                && IcePickConfig.isShatterable(cube)
                && !IcePickConfig.isFunctionalityDisabled(cube)
                && !cube.isFizzling()
                && !(cube instanceof CopyCubeBase && ((CopyCubeBase)cube).isCopiedGlassHeadShatterProfile());
        if (!this.glacier$shatterCandidate) return;
        this.glacier$wasGroundedBeforeTick = cube.isOnGround();
        this.glacier$fallSpeedBeforeTick = GlassCube.getGravityRelativeFallSpeed(cube, cube.oldDeltaY);
        this.glacier$motionBeforeTick = cube.getDeltaMovement();
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void glacier$tickLivingCube(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        glacier$finishShatterableImpact(cube);
        glacier$finishFrictionlessMotion(cube);
        if (!cube.isAlive()) return;
        if (cube.level.isClientSide || !IcePickConfig.isLiving(cube)
                || IcePickConfig.isFunctionalityDisabled(cube)
                || cube instanceof HoppingCube || cube instanceof BunnyCube
                || cube instanceof CopyCubeBase && ((CopyCubeBase)cube).hasNativeLivingCopiedProfile()
                || CubeLockdown.isPositionLocked(cube) || CubeLockdown.hasNoEntityCollision(cube)
                || cube.isFizzling() || cube.isPassenger()) {
            return;
        }

        CompoundNBT data = cube.getPersistentData();
        int cooldown = Math.max(0, data.getInt(GLACIER$LIVING_COOLDOWN));

        if (GravityAwareCubeMotion.isTopBlocked(cube)) {
            cube.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(cube));
            cube.hasImpulse = true;
            data.putInt(GLACIER$LIVING_COOLDOWN, 8);
            return;
        }

        if (!cube.isOnGround()) {
            if (cooldown > 0) data.putInt(GLACIER$LIVING_COOLDOWN, cooldown - 1);
            return;
        }

        // Living keeps the Hopping Cube's "do not move while watched" rule, but removes its flee/out-of-view direction selection.
        if (glacier$isViewedByPlayer(cube)) {
            data.putInt(GLACIER$LIVING_COOLDOWN, 10);
            return;
        }

        if (cooldown > 0) {
            data.putInt(GLACIER$LIVING_COOLDOWN, cooldown - 1);
            return;
        }

        Vector3d hop = glacier$randomHopVector(cube);
        double localUp = 0.42D + cube.level.random.nextDouble() * 0.25D;
        glacier$faceHopDirection(cube, hop.x, hop.z);
        cube.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                cube, new Vector3d(hop.x, localUp, hop.z)));
        cube.hasImpulse = true;
        data.putInt(GLACIER$LIVING_COOLDOWN, 20 + cube.level.random.nextInt(45));
    }

    @Unique
    private void glacier$finishFrictionlessMotion(Cube cube) {
        if (!this.glacier$frictionlessCandidate) return;
        this.glacier$frictionlessCandidate = false;
        if (cube == null || !cube.isAlive() || !IcePickConfig.isFrictionless(cube)
                || CubeLockdown.isPositionLocked(cube) || CubeLockdown.hasNoEntityCollision(cube)
                || cube.isFizzling() || cube.isPassenger()) {
            this.glacier$frictionlessCarryValid = false;
            return;
        }
        if (cube.horizontalCollision) {
            this.glacier$frictionlessCarryValid = false;
            this.glacier$frictionlessCarryTangent = Vector3d.ZERO;
            return;
        }

        Vector3d beforeLocal = GravityModCompat.worldToLocal(cube, this.glacier$frictionlessMotionBeforeTick);
        Vector3d afterLocal = GravityModCompat.worldToLocal(cube, cube.getDeltaMovement());
        double beforeHorizontalSqr = beforeLocal.x * beforeLocal.x + beforeLocal.z * beforeLocal.z;
        double afterHorizontalSqr = afterLocal.x * afterLocal.x + afterLocal.z * afterLocal.z;

        if (GravityModCompat.isCubePhysicsControlling(cube)) {
            /*
             * Keep a persistent accepted tangent for the next CubePhysics step. v414 cleared
             * these fields every rigid tick, which made the supposed carry path dead code.
             * A real horizontal collision is handled above and clears the carry. Otherwise a
             * stronger/newly-directed solver result becomes the new carry; ordinary same-direction
             * damping is repaired without ever replacing local Y.
             */
            Vector3d carryLocal = this.glacier$frictionlessCarryValid
                    ? GravityModCompat.worldToLocal(cube, this.glacier$frictionlessCarryTangent)
                    : Vector3d.ZERO;
            double carryHorizontalSqr = carryLocal.x * carryLocal.x + carryLocal.z * carryLocal.z;
            double alignment = afterLocal.x * carryLocal.x + afterLocal.z * carryLocal.z;

            if (!this.glacier$frictionlessCarryValid || carryHorizontalSqr <= 1.0E-8D) {
                if (afterHorizontalSqr > 1.0E-8D) {
                    this.glacier$frictionlessCarryTangent = cube.getDeltaMovement();
                    this.glacier$frictionlessCarryValid = true;
                }
                return;
            }

            // New acceleration or an actual direction change belongs to Gravity Mod/the collision
            // solver. Accept it instead of forcing the old glide vector back onto the cube.
            if (afterHorizontalSqr > carryHorizontalSqr * 1.0201D
                    || (afterHorizontalSqr > 1.0E-8D && alignment < 0.0D)) {
                this.glacier$frictionlessCarryTangent = cube.getDeltaMovement();
                this.glacier$frictionlessCarryValid = true;
                return;
            }

            if (afterHorizontalSqr + 1.0E-10D < carryHorizontalSqr * 0.9801D) {
                Vector3d restoredLocal = new Vector3d(
                        carryLocal.x * 0.995D,
                        afterLocal.y,
                        carryLocal.z * 0.995D);
                cube.setDeltaMovement(GravityModCompat.localToWorld(cube, restoredLocal));
                cube.hasImpulse = true;
            }

            this.glacier$frictionlessCarryTangent = cube.getDeltaMovement();
            this.glacier$frictionlessCarryValid = true;
            return;
        }

        if (!cube.isOnGround()) {
            this.glacier$frictionlessCarryValid = false;
            return;
        }
        if (beforeHorizontalSqr <= 1.0E-8D || afterHorizontalSqr >= beforeHorizontalSqr - 1.0E-8D) {
            if (afterHorizontalSqr > 1.0E-8D) {
                this.glacier$frictionlessCarryTangent = cube.getDeltaMovement();
                this.glacier$frictionlessCarryValid = true;
            }
            return;
        }

        // Non-rigid path keeps Glacier's normal ice-like glide behavior.
        Vector3d restoredLocal = new Vector3d(beforeLocal.x * 0.98D, afterLocal.y, beforeLocal.z * 0.98D);
        cube.setDeltaMovement(GravityModCompat.localToWorld(cube, restoredLocal));
        this.glacier$frictionlessCarryTangent = cube.getDeltaMovement();
        this.glacier$frictionlessCarryValid = true;
        cube.hasImpulse = true;
    }

    @Unique
    private static void glacier$updatePropulsionGelFrictionless(Cube cube) {
        if (cube == null || cube.level == null || !cube.isAlive()) return;
        boolean touching = false;
        if (!IcePickConfig.ignoresGels(cube)) {
            BlockPos pos = cube.blockPosition();
            BlockState state = cube.level.getBlockState(pos);
            touching = state.getBlock() instanceof PropulsionGelBlock
                    && PropulsionGelBlock.actuallyOnSpeedGel(pos, state, cube);
        }
        if (touching) cube.getPersistentData().putBoolean("GlacierPropulsionGelFrictionless", true);
        else cube.getPersistentData().remove("GlacierPropulsionGelFrictionless");
    }

    @Unique
    private void glacier$finishShatterableImpact(Cube cube) {
        if (!this.glacier$shatterCandidate) return;
        this.glacier$shatterCandidate = false;
        if (cube == null || !cube.isAlive() || cube.level.isClientSide
                || !IcePickConfig.isShatterable(cube)
                || IcePickConfig.isFunctionalityDisabled(cube) || cube.isFizzling()) return;

        if (this.glacier$fallSpeedBeforeTick < -GLACIER$SHATTER_FALL_SPEED) {
            PlayerEntity headVictim = GlassCube.findPlayerHeadShatterVictim(
                    cube, this.glacier$fallSpeedBeforeTick, this.glacier$motionBeforeTick);
            if (headVictim != null) {
                GlassCube.hurtPlayerForHeadShatter(cube, headVictim);
                GlassCube.shatterEntityLikeGlass(cube);
                return;
            }
        }

        if (cube.isOnGround() && !this.glacier$wasGroundedBeforeTick
                && this.glacier$fallSpeedBeforeTick < -GLACIER$SHATTER_FALL_SPEED
                && !GlassCube.isGlassCubeSoftLanding(cube)) {
            GlassCube.shatterEntityLikeGlass(cube);
        }
    }

    @Unique
    private static boolean glacier$isViewedByPlayer(Cube cube) {
        List<PlayerEntity> players = cube.level.getEntitiesOfClass(PlayerEntity.class,
                cube.getBoundingBox().inflate(GLACIER$PLAYER_SCAN_RADIUS));
        for (PlayerEntity player : players) {
            if (player.isSpectator() || player.distanceTo(cube) >= GLACIER$PLAYER_SCAN_RADIUS) continue;
            Vector3d eye = player.getEyePosition(1.0F);
            Vector3d look = player.getLookAngle().normalize();
            for (Vector3d sample : GravityAwareCubeMotion.getVisibilitySamplePoints(cube)) {
                Vector3d toSample = sample.subtract(eye);
                if (toSample.lengthSqr() < 1.0E-4D) continue;
                if (look.dot(toSample.normalize()) > GLACIER$MAX_FOV_DOT
                        && glacier$hasClearBlockSight(cube, player, eye, sample)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static boolean glacier$hasClearBlockSight(Cube cube, PlayerEntity player,
                                                       Vector3d from, Vector3d to) {
        RayTraceContext context = new RayTraceContext(from, to,
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, player);
        BlockRayTraceResult result = cube.level.clip(context);
        return result.getType() == RayTraceResult.Type.MISS;
    }

    @Unique
    private static Vector3d glacier$randomHopVector(Cube cube) {
        double angle = cube.level.random.nextDouble() * Math.PI * 2.0D;
        double speed = 0.32D + cube.level.random.nextDouble() * 0.23D;
        return new Vector3d(Math.cos(angle) * speed, 0.0D, Math.sin(angle) * speed);
    }

    @Unique
    private static void glacier$faceHopDirection(Cube cube, double x, double z) {
        if (Math.abs(x) < 1.0E-4D && Math.abs(z) < 1.0E-4D) return;
        float yaw = (float)(MathHelper.atan2(z, x) * (180.0D / Math.PI)) - 90.0F;
        cube.yRot = yaw;
        cube.yRotO = yaw;
        cube.yBodyRot = yaw;
        cube.yBodyRotO = yaw;
        cube.yHeadRot = yaw;
        cube.yHeadRotO = yaw;
    }
}
