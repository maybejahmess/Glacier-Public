package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

import java.util.List;

/** PortalMod-style cube variant for Glacier. */
public class HoppingCube extends Cube {
    private static final double PLAYER_SCAN_RADIUS = 18.0D;

    // Server code cannot read the client's actual FOV slider, so this uses a conservative "maximum practical FOV" cone.
    private static final double MAX_FOV_HALF_ANGLE_DEGREES = 75.0D;
    private static final double MAX_FOV_DOT = Math.cos(Math.toRadians(MAX_FOV_HALF_ANGLE_DEGREES));

    private int hopCooldown = 20;

    public HoppingCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
        IcePickConfig.setFlag(this, IcePickConfig.LIVING, true);
    }

    @Override
    public void tick() {
        super.tick();

        if (!IcePickConfig.isLiving(this) || IcePickConfig.isFunctionalityDisabled(this)) {
            return;
        }

        if (this.level.isClientSide || this.isFizzling() || this.isPassenger()) {
            return;
        }

        if (isTopBlocked()) {
            // If a player or another cube is standing on top, stay still so stacked cubes work like normal PortalMod cubes instead of jittering or.
            this.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(this));
            this.hasImpulse = true;
            this.hopCooldown = 8;
            return;
        }

        if (this.hopCooldown > 0) {
            this.hopCooldown--;
            return;
        }

        ViewInfo nearestViewer = getNearestViewingPlayerInfo();
        if (nearestViewer == null) {
            Vector3d hop = chooseOutOfViewHopDirection();
            double y = 0.42D + this.random.nextDouble() * 0.25D;

            faceHopDirection(hop.x, hop.z);
            this.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                    this, new Vector3d(hop.x, y, hop.z)));
            this.hasImpulse = true;
            this.hopCooldown = 20 + this.random.nextInt(45);
        } else {
            this.hopCooldown = 10;
        }
    }

    private boolean isTopBlocked() {
        return GravityAwareCubeMotion.isTopBlocked(this);
    }

    private ViewInfo getNearestViewingPlayerInfo() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(PLAYER_SCAN_RADIUS));
        ViewInfo closest = null;

        for (PlayerEntity player : players) {
            if (player.isSpectator()) continue;
            if (player.distanceTo(this) >= PLAYER_SCAN_RADIUS) continue;

            Vector3d eye = player.getEyePosition(1.0F);
            Vector3d look = player.getLookAngle().normalize();

            for (Vector3d sample : getVisibilitySamplePoints()) {
                Vector3d toSample = sample.subtract(eye);
                double distanceSqr = toSample.lengthSqr();
                if (distanceSqr < 0.0001D) continue;

                double dot = look.dot(toSample.normalize());

                // Wide max-FOV check.
                if (dot > MAX_FOV_DOT && hasClearBlockSight(player, eye, sample)) {
                    if (closest == null || distanceSqr < closest.distanceSqr) {
                        closest = new ViewInfo(player, eye, look, distanceSqr);
                    }
                }
            }
        }

        return closest;
    }

    private Vector3d chooseOutOfViewHopDirection() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(PLAYER_SCAN_RADIUS));
        PlayerEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (PlayerEntity player : players) {
            if (player.isSpectator()) continue;

            double distance = player.distanceToSqr(this);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }

        if (nearest == null) {
            return randomHopVector();
        }

        Vector3d eye = nearest.getEyePosition(1.0F);
        Vector3d look = GravityModCompat.worldToLocal(this, nearest.getLookAngle()).normalize();
        Vector3d toCubeWorld = this.getBoundingBox().getCenter().subtract(eye);
        Vector3d toCube = GravityModCompat.worldToLocal(this, toCubeWorld);
        Vector3d horizontalLook = new Vector3d(look.x, 0.0D, look.z);
        if (horizontalLook.lengthSqr() < 0.0001D) {
            return randomHopVector();
        }
        horizontalLook = horizontalLook.normalize();

        Vector3d horizontalToCube = new Vector3d(toCube.x, 0.0D, toCube.z);
        if (horizontalToCube.lengthSqr() < 0.0001D) {
            return randomHopVector();
        }

        // Prefer moving farther away from the player's sight line instead of randomly hopping back across the screen.
        Vector3d projectedOnLook = horizontalLook.scale(horizontalToCube.dot(horizontalLook));
        Vector3d awayFromViewLine = horizontalToCube.subtract(projectedOnLook);

        if (awayFromViewLine.lengthSqr() < 0.0001D) {
            // If almost exactly centered behind/in front, move sideways instead of into view.
            awayFromViewLine = new Vector3d(-horizontalLook.z, 0.0D, horizontalLook.x);
            if (this.random.nextBoolean()) {
                awayFromViewLine = awayFromViewLine.scale(-1.0D);
            }
        }

        Vector3d preferred = awayFromViewLine.normalize();

        // Add a small random wobble, but keep the main vector biased out of the player's FOV.
        Vector3d random = randomHopVector().normalize().scale(0.18D);
        Vector3d hop = preferred.scale(0.50D).add(random);

        if (hop.lengthSqr() < 0.0001D) {
            return randomHopVector();
        }

        return hop.normalize().scale(0.55D);
    }

    private Vector3d randomHopVector() {
        double x = (this.random.nextDouble() - 0.5D) * 0.55D;
        double z = (this.random.nextDouble() - 0.5D) * 0.55D;
        if (Math.abs(x) < 0.0001D && Math.abs(z) < 0.0001D) {
            x = 0.35D;
        }
        return new Vector3d(x, 0.0D, z);
    }

    private Vector3d[] getVisibilitySamplePoints() {
        return GravityAwareCubeMotion.getVisibilitySamplePoints(this);
    }

    private boolean hasClearBlockSight(PlayerEntity player, Vector3d from, Vector3d to) {
        RayTraceContext context = new RayTraceContext(from, to,
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, player);
        BlockRayTraceResult result = this.level.clip(context);
        return result.getType() == RayTraceResult.Type.MISS;
    }

    private void faceHopDirection(double x, double z) {
        if (Math.abs(x) < 0.0001D && Math.abs(z) < 0.0001D) {
            return;
        }

        float targetYaw = (float)(MathHelper.atan2(z, x) * (180.0D / Math.PI)) - 90.0F;
        this.yRot = targetYaw;
        this.yRotO = targetYaw;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.HOPPING_CUBE.get());
    }

    private static final class ViewInfo {
        private final PlayerEntity player;
        private final Vector3d eye;
        private final Vector3d look;
        private final double distanceSqr;

        private ViewInfo(PlayerEntity player, Vector3d eye, Vector3d look, double distanceSqr) {
            this.player = player;
            this.eye = eye;
            this.look = look;
            this.distanceSqr = distanceSqr;
        }
    }
}
