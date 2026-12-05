package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.portalgun.PortalGun;

public class BoulderCube extends Cube {
    public static final double DEFAULT_WEIGHT = 2.0D;
    public static final double HELD_INERTIA_MULTIPLIER = 1.65D;

    public BoulderCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public boolean pickUp(PlayerEntity player) {
        if (player == null || !isHoldingPortalGun(player)) {
            return false;
        }
        return super.pickUp(player);
    }

    private static boolean isHoldingPortalGun(PlayerEntity player) {
        return player.getMainHandItem().getItem() instanceof PortalGun
                || player.getOffhandItem().getItem() instanceof PortalGun;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.BOULDER_CUBE.get());
    }
}
