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
 * Gravity Mod adds PortalMod cubes a second time in CubePhysics#collectCubes after the
 * ordinary World entity-collision stream. That second OBB pass was reintroducing the
 * WaterCube/WireMeshCube collision even though Glacier had already filtered vanilla
 * collision shapes. Filter the pair at the exact Gravity Mod source that constructs the
 * rigid-body cube obstacle.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubePhysics", remap = false)
public abstract class GravityModWaterWireMeshCubePhysicsMixin {
    @Dynamic("Gravity Mod CubePhysics#collectCubes")
    @Redirect(
            method = "collectCubes",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/List;"
            ),
            require = 0,
            remap = false
    )
    private static List<Entity> glacier$omitWaterWireMeshRigidPair(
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
