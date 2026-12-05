package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.CubeBuoyancyState;
import net.glacier.common.CubeFluidContact;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.init.FluidTagInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Applies stable configurable water/goo/lava buoyancy to every Cube family. */
@Mixin(Cube.class)
public abstract class CubeBuoyancyMixin implements CubeBuoyancyState {
    @Unique private static final double glacier$horizontalFluidDrag = 0.92D;
    @Unique private static final double glacier$verticalDamping = 0.30D;
    @Unique private static final double glacier$surfaceSpring = 0.18D;
    @Unique private static final double glacier$maximumVerticalSpeed = 0.14D;
    @Unique private static final double glacier$restError = 0.018D;
    @Unique private static final double glacier$restSpeed = 0.010D;
    @Unique private static final int glacier$surfaceScanAbove = 12;
    @Unique private static final double glacier$riderHorizontalOverlap = 0.045D;
    @Unique private static final double glacier$riderBelowTopTolerance = 0.10D;
    @Unique private static final double glacier$riderAboveTopTolerance = 0.24D;
    @Unique private static final double glacier$maximumCarryStepSqr = 1.0D;

    @Unique private Vector3d glacier$buoyancyTickStart = Vector3d.ZERO;
    @Unique private List<PlayerEntity> glacier$buoyantRiders = Collections.emptyList();
    @Unique private boolean glacier$buoyancyWasActive;

    @Override
    public boolean glacier$isBuoyancyActiveThisTick() {
        return this.glacier$buoyancyWasActive;
    }

    /** Capture riders before the Cube moves. */
    @Inject(method = "tick()V", at = @At("HEAD"))
    private void glacier$captureBuoyantRiders(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        this.glacier$buoyancyTickStart = cube.position();
        this.glacier$buoyantRiders = Collections.emptyList();
        this.glacier$buoyancyWasActive = glacier$canApplyBuoyancy(cube)
                && glacier$findSelectedFluidSurface(cube) != null;

        if (!this.glacier$buoyancyWasActive || cube.level.isClientSide) {
            return;
        }

        AxisAlignedBB platformBox = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        if (platformBox == null) {
            platformBox = cube.getBoundingBox();
        }

        AxisAlignedBB scanBox = platformBox.inflate(0.20D, 0.30D, 0.20D);
        List<PlayerEntity> candidates = cube.level.getEntitiesOfClass(
                PlayerEntity.class,
                scanBox,
                player -> player != null && player.isAlive() && !player.isPassenger()
                        && !player.isSpectator());
        if (candidates.isEmpty()) {
            return;
        }

        List<PlayerEntity> riders = new ArrayList<>();
        for (PlayerEntity player : candidates) {
            if (glacier$isStandingOnPlatform(player, platformBox)) {
                riders.add(player);
                OrbitRiderSupportTracker.markSupported(player, cube);
            }
        }
        if (!riders.isEmpty()) {
            this.glacier$buoyantRiders = riders;
        }
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void glacier$applyConfiguredBuoyancy(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        // Lava may mark an entity as burning during Entity#baseTick after the Forge living-update callback.
        if (CubeFluidContact.isTouchingLava(cube)) {
            cube.clearFire();
        }
        if (!glacier$canApplyBuoyancy(cube)) {
            this.glacier$buoyantRiders = Collections.emptyList();
            this.glacier$buoyancyWasActive = false;
            return;
        }

        Double surfaceY = glacier$findSelectedFluidSurface(cube);
        if (surfaceY == null) {
            this.glacier$buoyantRiders = Collections.emptyList();
            this.glacier$buoyancyWasActive = false;
            return;
        }

        if (this.glacier$buoyancyWasActive && !cube.level.isClientSide) {
            Vector3d platformMovement = cube.position().subtract(this.glacier$buoyancyTickStart);
            glacier$carryStandingPlayers(cube, platformMovement, this.glacier$buoyantRiders);
        }
        this.glacier$buoyantRiders = Collections.emptyList();
        this.glacier$buoyancyWasActive = true;

        AxisAlignedBB physicalBox = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        if (physicalBox == null) {
            physicalBox = cube.getBoundingBox();
        }
        double centerY = (physicalBox.minY + physicalBox.maxY) * 0.5D;
        double error = surfaceY - centerY;
        Vector3d motion = cube.getDeltaMovement();

        /* The fluid surface is the target for the physical model's centre, which leaves exactly half of the Cube submerged. */
        double vertical = motion.y * glacier$verticalDamping + error * glacier$surfaceSpring;
        vertical = MathHelper.clamp(vertical,
                -glacier$maximumVerticalSpeed, glacier$maximumVerticalSpeed);
        if (Math.abs(error) <= glacier$restError
                && Math.abs(motion.y) <= glacier$maximumVerticalSpeed + glacier$restSpeed) {
            // Cancel the gravity/drag velocity that LivingEntity leaves queued for the next tick.
            vertical = 0.0D;
        }

        cube.setDeltaMovement(
                motion.x * glacier$horizontalFluidDrag,
                vertical,
                motion.z * glacier$horizontalFluidDrag);
        cube.fallDistance = 0.0F;
        cube.hasImpulse = true;
    }

    @Unique
    private static boolean glacier$canApplyBuoyancy(Cube cube) {
        return IcePickConfig.isBuoyant(cube)
                && !cube.isFizzling()
                && !cube.isPassenger()
                && !CubeLockdown.isPositionLocked(cube)
                && !CubeDropperStateHelper.isInsideDropper(cube);
    }

    @Unique
    private static boolean glacier$isStandingOnPlatform(PlayerEntity player,
                                                         AxisAlignedBB platformBox) {
        AxisAlignedBB playerBox = player.getBoundingBox();
        double xOverlap = Math.min(playerBox.maxX, platformBox.maxX)
                - Math.max(playerBox.minX, platformBox.minX);
        double zOverlap = Math.min(playerBox.maxZ, platformBox.maxZ)
                - Math.max(playerBox.minZ, platformBox.minZ);
        if (xOverlap <= glacier$riderHorizontalOverlap
                || zOverlap <= glacier$riderHorizontalOverlap) {
            return false;
        }

        double feet = playerBox.minY;
        double top = platformBox.maxY;
        return feet >= top - glacier$riderBelowTopTolerance
                && feet <= top + glacier$riderAboveTopTolerance
                && player.getDeltaMovement().y <= 0.18D;
    }

    @Unique
    private static void glacier$carryStandingPlayers(Cube cube,
                                                      Vector3d platformMovement,
                                                      List<PlayerEntity> riders) {
        if (riders == null || riders.isEmpty() || platformMovement == null
                || platformMovement.lengthSqr() <= 1.0E-10D
                || platformMovement.lengthSqr() > glacier$maximumCarryStepSqr) {
            return;
        }

        for (PlayerEntity player : riders) {
            if (player == null || !player.isAlive() || player.isPassenger()
                    || player.level != cube.level
                    || PortalModNativeMomentumGuard.isProtected(player)) {
                continue;
            }

            Vector3d clippedMovement;
            OrbitRiderCarryCollisionContext.enter(player, cube);
            try {
                clippedMovement = ((EntityCollisionInvoker)player)
                        .glacier$clipMovementAgainstCollisions(platformMovement);
            } finally {
                OrbitRiderCarryCollisionContext.exit(player, cube);
            }
            if (clippedMovement == null
                    || !Double.isFinite(clippedMovement.x)
                    || !Double.isFinite(clippedMovement.y)
                    || !Double.isFinite(clippedMovement.z)) {
                continue;
            }

            player.setPos(
                    player.getX() + clippedMovement.x,
                    player.getY() + clippedMovement.y,
                    player.getZ() + clippedMovement.z);
            Vector3d playerMotion = player.getDeltaMovement();
            if (playerMotion.y < 0.0D) {
                player.setDeltaMovement(playerMotion.x, 0.0D, playerMotion.z);
            }
            player.fallDistance = 0.0F;
            player.setOnGround(true);
            player.hasImpulse = true;
            OrbitRiderSupportTracker.markSupported(player, cube);
        }
    }

    /** Finds the real top of any selected fluid column touching the Cube. */
    @Unique
    private static Double glacier$findSelectedFluidSurface(Cube cube) {
        AxisAlignedBB physicalBox = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        AxisAlignedBB box = (physicalBox == null ? cube.getBoundingBox() : physicalBox)
                .deflate(0.001D);
        int minX = MathHelper.floor(box.minX);
        int maxX = MathHelper.floor(box.maxX);
        int minZ = MathHelper.floor(box.minZ);
        int maxZ = MathHelper.floor(box.maxZ);
        int minY = MathHelper.floor(box.minY) - 1;
        int intersectMaxY = MathHelper.floor(box.maxY);
        int scanMaxY = intersectMaxY + glacier$surfaceScanAbove;

        boolean touchingSelectedFluid = false;
        double highestSurface = -Double.MAX_VALUE;
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int touchingY = Integer.MIN_VALUE;
                for (int y = minY; y <= intersectMaxY; y++) {
                    pos.set(x, y, z);
                    FluidState state = cube.level.getFluidState(pos);
                    if (!glacier$isSelectedFluid(cube, state)) continue;

                    double surface = y + state.getHeight(cube.level, pos);
                    if (surface > box.minY + 0.001D && y < box.maxY - 0.001D) {
                        touchingY = y;
                        touchingSelectedFluid = true;
                        break;
                    }
                }
                if (touchingY == Integer.MIN_VALUE) continue;

                // Follow only the contiguous selected-fluid column touching this Cube.
                double columnSurface = -Double.MAX_VALUE;
                for (int y = touchingY; y <= scanMaxY; y++) {
                    pos.set(x, y, z);
                    FluidState state = cube.level.getFluidState(pos);
                    if (!glacier$isSelectedFluid(cube, state)) break;
                    columnSurface = y + state.getHeight(cube.level, pos);
                }
                if (columnSurface > highestSurface) highestSurface = columnSurface;
            }
        }

        return touchingSelectedFluid && Double.isFinite(highestSurface)
                ? highestSurface : null;
    }

    @Unique
    private static boolean glacier$isSelectedFluid(Cube cube, FluidState state) {
        if (state == null || state.isEmpty()) return false;
        return (IcePickConfig.floatsOnWater(cube) && state.is(FluidTags.WATER))
                || (IcePickConfig.floatsOnGoo(cube) && state.is(FluidTagInit.GOO))
                || (IcePickConfig.floatsOnLava(cube) && state.is(FluidTags.LAVA));
    }
}
