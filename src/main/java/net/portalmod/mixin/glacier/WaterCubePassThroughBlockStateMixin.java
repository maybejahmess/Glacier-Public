package net.portalmod.mixin.glacier;

import net.glacier.util.WaterCubeCollisionContext;
import net.glacier.compat.GravityCubePhysicsCollisionContext;
import net.glacier.util.WaterCubePassThrough;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class WaterCubePassThroughBlockStateMixin {
    @Inject(
            method = "getCollisionShape(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/shapes/ISelectionContext;)Lnet/minecraft/util/math/shapes/VoxelShape;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void glacier$removeTaggedCollisionForWaterCube(
            IBlockReader level,
            BlockPos pos,
            ISelectionContext context,
            CallbackInfoReturnable<VoxelShape> cir) {
        net.minecraft.entity.Entity active = WaterCubeCollisionContext.current();
        WaterCube cube = active instanceof WaterCube ? (WaterCube) active : null;
        if (cube == null) {
            net.minecraft.entity.Entity gravityCube = GravityCubePhysicsCollisionContext.getActiveCube(level);
            if (gravityCube instanceof WaterCube) {
                cube = (WaterCube) gravityCube;
            }
        }
        if (cube == null) return;

        BlockState state = (BlockState) (Object) this;
        if (WaterCubePassThrough.shouldPassThrough(cube, state)) {
            cir.setReturnValue(VoxelShapes.empty());
        }
    }
}
