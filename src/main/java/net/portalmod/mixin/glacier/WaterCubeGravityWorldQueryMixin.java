package net.portalmod.mixin.glacier;

import net.glacier.compat.GravityCubePhysicsCollisionContext;
import net.glacier.util.WaterCubeCollisionContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Authoritative WaterCube <-> WireMeshCube pass-through filter while either cube is moving.
 *
 * Gravity Mod asks World#getEntities from several different rigid/model collision paths. Earlier
 * fixes targeted two known helper methods, but another entity-query path can still re-introduce the
 * Wire Mesh Cube as an obstacle. Filtering the pair at the World entity-query boundary, only while
 * the Water Cube movement/rigid-step context is active, covers all of those paths without changing
 * normal entity queries outside the active Water/Wire-Mesh move.
 */
@Mixin(World.class)
public abstract class WaterCubeGravityWorldQueryMixin {
    @Inject(
            method = "getEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void glacier$removeWaterWireMeshPairFromActiveMove(
            Entity except,
            AxisAlignedBB query,
            Predicate<? super Entity> predicate,
            CallbackInfoReturnable<List<Entity>> cir) {
        World level = (World) (Object) this;

        Entity active = WaterCubeCollisionContext.current();
        if (active == null || active.level != level) {
            active = GravityCubePhysicsCollisionContext.getActiveCube(level);
        }
        if (!(active instanceof WaterCube) && !(active instanceof WireMeshCube)) {
            return;
        }

        boolean waterMoving = active instanceof WaterCube;
        List<Entity> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) {
            return;
        }

        List<Entity> filtered = null;
        for (int i = 0; i < original.size(); i++) {
            Entity candidate = original.get(i);
            boolean passThroughPair = waterMoving
                    ? candidate instanceof WireMeshCube
                    : candidate instanceof WaterCube;
            if (!passThroughPair) {
                continue;
            }
            if (filtered == null) {
                filtered = new ArrayList<>(original);
            }
            filtered.remove(candidate);
        }

        if (filtered != null) {
            cir.setReturnValue(filtered);
        }
    }
}
