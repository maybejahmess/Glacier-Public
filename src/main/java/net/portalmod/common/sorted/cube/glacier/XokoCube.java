package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.glacier.init.SoundInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

public class XokoCube extends Cube {
    private int uwuCooldown = 0;
    public XokoCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.uwuCooldown > 0) {
            this.uwuCooldown--;
        }

        if (!this.level.isClientSide && this.uwuCooldown <= 0 && !this.isFizzling()) {
            boolean touchingNullCube = !this.level.getEntitiesOfClass(NullCube.class, this.getBoundingBox().inflate(0.08D),
                    cube -> cube != null && !cube.isFizzling()).isEmpty();

            // Roll once per second while the Xoko Cube and Null Cube are touching.
            if (touchingNullCube && this.tickCount % 20 == 0 && this.random.nextInt(100) < 8) {
                this.level.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundInit.UWU.get(), SoundCategory.NEUTRAL, 0.5F, 1.0F);
                this.uwuCooldown = 80 + this.random.nextInt(160);
            }
        }
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.XOKO_CUBE.get());
    }
}
