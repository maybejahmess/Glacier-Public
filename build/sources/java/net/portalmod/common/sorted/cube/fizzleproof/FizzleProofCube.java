package net.portalmod.common.sorted.cube.fizzleproof;

import net.minecraft.entity.EntityType;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.item.ItemStack;
import net.glacier.init.ItemInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerFieldBlock;
import net.portalmod.core.util.ModUtil;
import java.util.stream.Stream;
import net.portalmod.common.sorted.cube.Cube;

/** Fizzle-Proof Cube. */
public class FizzleProofCube extends Cube {
    public FizzleProofCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public boolean shouldCheckForFizzlers() {
        if (IcePickConfig.isFunctionalityDisabled(this)) {
            return super.shouldCheckForFizzlers();
        }
        // Keep normal PortalMod fizzlers ignored by overriding the check itself.
        return !this.isFizzling();
    }

    @Override
    public void checkForFizzlers(Entity entity) {
        if (IcePickConfig.ignoresFizzlers(this) || !this.shouldCheckForFizzlers()) return;
        if (IcePickConfig.isFunctionalityDisabled(this)) {
            super.checkForFizzlers(entity);
            return;
        }

        AxisAlignedBB oldBox = this.boundingBoxAtPos(entity, ModUtil.getOldPos(entity));
        AxisAlignedBB movementBox = entity.getBoundingBox().minmax(oldBox);
        Stream<BlockPos> collidedPositions = BlockPos.betweenClosedStream(movementBox);

        collidedPositions.forEach(pos -> {
            BlockState state = entity.level.getBlockState(pos);
            if (this.isInsideFizzleProofCubeFizzler(pos, state, movementBox)) {
                this.onTouchingFizzler();
            }
        });
    }

    private boolean isInsideFizzleProofCubeFizzler(BlockPos pos, BlockState state, AxisAlignedBB box) {
        Block block = state.getBlock();

        if (block instanceof FizzleProofCubeFizzlerFieldBlock) {
            return ((FizzleProofCubeFizzlerFieldBlock) block).isInsideField(box, pos, state);
        }

        if (block instanceof FizzleProofCubeFizzlerEmitterBlock) {
            return ((FizzleProofCubeFizzlerEmitterBlock) block).isInsideField(box, pos, state);
        }

        return false;
    }

    @Override
    public void onTouchingFizzler() {
        // Normal fizzlers are ignored by checkForFizzlers(...), but the special Fizzle-Proof Cube Fizzler still uses the vanilla cube fizzle sequence.
        super.onTouchingFizzler();
    }
    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.FIZZLE_PROOF_CUBE.get());
    }

}
