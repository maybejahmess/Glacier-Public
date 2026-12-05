package net.portalmod.common.sorted.cube.glacier;

import net.glacier.util.IcePickConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

/** Base for Glacier cubes that let Thermal Discouragement Beams pass through. */
public abstract class AbstractLaserPassThroughCube extends Cube {
    private static final DataParameter<Boolean> LASER_ACTIVE_DATA =
            EntityDataManager.defineId(AbstractLaserPassThroughCube.class, DataSerializers.BOOLEAN);

    private int laserActiveTicks = 0;

    public AbstractLaserPassThroughCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(LASER_ACTIVE_DATA, false);
    }

    @Override
    public void tick() {
        super.tick();
        this.laserActiveTicks = Math.max(0, this.laserActiveTicks - 1);
        if (!this.level.isClientSide && this.laserActiveTicks <= 0 && this.entityData.get(LASER_ACTIVE_DATA)) {
            this.entityData.set(LASER_ACTIVE_DATA, false);
        }
    }

    public void markLaserPassingThrough() {
        if (IcePickConfig.isFunctionalityDisabled(this)) {
            this.laserActiveTicks = 0;
            if (!this.level.isClientSide && this.entityData.get(LASER_ACTIVE_DATA)) {
                this.entityData.set(LASER_ACTIVE_DATA, false);
            }
            return;
        }
        this.laserActiveTicks = Math.max(this.laserActiveTicks, 3);
        if (!this.level.isClientSide && !this.entityData.get(LASER_ACTIVE_DATA)) {
            this.entityData.set(LASER_ACTIVE_DATA, true);
        }
    }

    public boolean isLaserPassingThrough() {
        return !IcePickConfig.isFunctionalityDisabled(this)
                && (this.entityData.get(LASER_ACTIVE_DATA) || this.laserActiveTicks > 0);
    }

    @Override
    public boolean isActive() {
        /* A beam passing through Glass/Wire Mesh cubes should not make the cube switch to its active/orange glow. */
        return super.isActive();
    }
}
