package net.portalmod.mixin.glacier;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Gravity Mod's model-collision helper has its own collectOtherCubes pass in addition to
 * CubePhysics#collectCubes. Filtering only CubePhysics leaves the authored model boxes of a
 * Wire Mesh Cube in this second obstacle list, so a Water Cube still collides whenever model
 * cube physics is enabled. Remove only the WaterCube <-> WireMeshCube pair from that exact pass.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubeModelCollisionHelper", remap = false)
public abstract class GravityModWaterWireMeshModelCollisionMixin {
    @Dynamic("Gravity Mod CubeModelCollisionHelper#collectOtherCubes")
    @Redirect(
            method = "collectOtherCubes",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/List;"
            ),
            require = 0,
            remap = false
    )
    private static List<Entity> glacier$omitWaterWireMeshModelPair(
            World level,
            Entity movingCube,
            AxisAlignedBB region,
            Predicate<? super Entity> predicate) {
        List<Entity> original = level.getEntities(movingCube, region, predicate);
        if (!(movingCube instanceof WaterCube) && !(movingCube instanceof WireMeshCube)) {
            return original;
        }

        boolean movingWater = movingCube instanceof WaterCube;
        List<Entity> filtered = new ArrayList<>(original.size());
        for (Entity other : original) {
            if (movingWater ? other instanceof WireMeshCube : other instanceof WaterCube) {
                continue;
            }
            filtered.add(other);
        }
        return filtered;
    }
}
