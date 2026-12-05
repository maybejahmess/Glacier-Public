package net.glacier.common.sorted.turret;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.network.IPacket;
import net.minecraft.util.HandSide;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

/** Dedicated-server placeholder for Glacier's custom turret entity ids. */
public class ServerSafeTurretEntity extends MobEntity {
    public ServerSafeTurretEntity(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
        this.setNoAi(true);
    }

    @Override
    protected void registerGoals() {
        // No server-side AI.
    }

    @Override
    public HandSide getMainArm() {
        return HandSide.RIGHT;
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
