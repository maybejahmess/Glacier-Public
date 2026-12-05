package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.collision.ModelCubeCollisionStreamFilter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Predicate;
import java.util.stream.Stream;

/** Filters model-Cube broad AABBs at Gravity Mod's alternate-gravity collision call site when that merged callback is available under its. */
@Mixin(value = Entity.class, priority = 100)
public abstract class GravityModEntityCollisionStreamMixin {
    @Dynamic("Gravity Mod EntityMixin#gravitymod$relativeCollide")
    @Redirect(
            method = "gravitymod$relativeCollide",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getEntityCollisions(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/stream/Stream;",
                    remap = true
            ),
            require = 0,
            remap = false
    )
    private Stream<VoxelShape> glacier$filterGravityModelCubeAabbs(
            World level,
            Entity movingEntity,
            AxisAlignedBB queryBox,
            Predicate<Entity> predicate) {
        Predicate<Entity> effectivePredicate = predicate;
        if (movingEntity instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity)movingEntity;
            effectivePredicate = candidate ->
                    (predicate == null || predicate.test(candidate))
                            && (!(candidate instanceof Cube)
                            || !ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(
                            player, (Cube)candidate));
        }

        Stream<VoxelShape> original = level.getEntityCollisions(
                movingEntity,
                queryBox,
                effectivePredicate
        );
        return ModelCubeCollisionStreamFilter.filter(
                level,
                movingEntity,
                queryBox,
                effectivePredicate,
                original
        );
    }
}
