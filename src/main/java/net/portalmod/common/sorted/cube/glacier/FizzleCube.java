package net.portalmod.common.sorted.cube.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.fizzleproof.FizzleProofCube;

import java.util.List;

public class FizzleCube extends Cube {
    private static final double CONTACT_EPSILON = 0.04D;

    public FizzleCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide
                || this.isFizzling()
                || IcePickConfig.isFunctionalityDisabled(this)) {
            return;
        }

        AxisAlignedBB physicalBounds = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB contactBox = (physicalBounds == null ? this.getBoundingBox() : physicalBounds)
                .inflate(0.8D + CONTACT_EPSILON);
        List<Cube> cubes = this.level.getEntitiesOfClass(
                Cube.class,
                contactBox,
                cube -> cube != this
                        && cube.isAlive()
                        && ModelCubeCollisionResolver.arePhysicalBodiesTouching(
                        this, cube, CONTACT_EPSILON));

        for (Cube cube : cubes) {
            if (cube instanceof FizzleCube) {
                if (!cube.isFizzling()) {
                    cube.onTouchingFizzler();
                }
                if (!this.isFizzling()) {
                    this.onTouchingFizzler();
                }
                break;
            }

            if (isFizzleProtected(cube)) {
                continue;
            }

            if (!cube.isFizzling()) {
                cube.onTouchingFizzler();
            }
        }
    }

    private static boolean isFizzleProtected(Cube cube) {
        if (cube instanceof FizzleProofCube) {
            return true;
        }
        if (cube instanceof CopyCubeBase && ((CopyCubeBase)cube).isCopiedFizzleProofProfile()) {
            return true;
        }
        return IcePickConfig.ignoresFizzlers(cube);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.FIZZLE_CUBE.get());
    }
}
