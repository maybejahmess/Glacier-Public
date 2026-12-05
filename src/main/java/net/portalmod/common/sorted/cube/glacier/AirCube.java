package net.portalmod.common.sorted.cube.glacier;

import net.glacier.common.CubeBuoyancyState;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

public class AirCube extends Cube {
    public static final double GRAVITY_STRENGTH = 0.25D;
    private static final double NORMAL_HORIZONTAL_AIR_DRAG = 0.91D;
    private static final double AIR_CUBE_HORIZONTAL_AIR_DRAG = 0.999D;
    private static final double NORMAL_VERTICAL_AIR_DRAG = 0.98D;
    private static final double AIR_CUBE_VERTICAL_AIR_DRAG = 0.9998D;

    public AirCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void onSpawnedByPlayer() {
        this.applyAirGravityStrength();
        super.onSpawnedByPlayer();
        this.applyAirGravityStrength();
    }

    @Override
    public void tick() {
        this.applyAirGravityStrength();
        super.tick();
        this.applyAirGravityStrength();
    }

    @Override
    public void travel(Vector3d travelVector) {
        this.applyAirGravityStrength();
        super.travel(travelVector);

        if (IcePickConfig.isFunctionalityDisabled(this)
                || IcePickConfig.isZeroGravity(this)
                || Math.abs(GravityModCompat.getStrength(this) - GRAVITY_STRENGTH) > 1.0E-6D
                || this.isPassenger()
                || this.isFizzling()
                || this.isOnGround()
                || this.horizontalCollision
                || this.verticalCollision
                || this.isInWater()
                || this.isInLava()) {
            return;
        }

        if (this instanceof CubeBuoyancyState
                && ((CubeBuoyancyState)this).glacier$isBuoyancyActiveThisTick()) {
            return;
        }

        Vector3d local = GravityModCompat.worldToLocal(this, this.getDeltaMovement());
        Vector3d reducedDrag = new Vector3d(
                local.x * (AIR_CUBE_HORIZONTAL_AIR_DRAG / NORMAL_HORIZONTAL_AIR_DRAG),
                local.y * (AIR_CUBE_VERTICAL_AIR_DRAG / NORMAL_VERTICAL_AIR_DRAG),
                local.z * (AIR_CUBE_HORIZONTAL_AIR_DRAG / NORMAL_HORIZONTAL_AIR_DRAG));
        this.setDeltaMovement(GravityModCompat.localToWorld(this, reducedDrag));
        this.hasImpulse = true;
    }

    private void applyAirGravityStrength() {
        if (IcePickConfig.isFunctionalityDisabled(this)) {
            this.setNoGravity(false);
            GravityModCompat.setStrength(this, 1.0D);
            return;
        }
        if (!IcePickConfig.isZeroGravity(this)) {
            this.setNoGravity(false);
            GravityModCompat.setStrength(this, GRAVITY_STRENGTH);
        }
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.AIR_CUBE.get());
    }
}
