package net.portalmod.common.sorted.copycube;

import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.IcePickConfig;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzler.FizzlerFieldBlock;

import javax.annotation.Nullable;
import java.util.List;

public class CopyCubeResetEmitterBlock extends FizzlerEmitterBlock {
    public CopyCubeResetEmitterBlock(Properties properties) {
        super(properties);
    }

    /** Copy Cube Reset emitters/fields form an isolated fizzler family. */
    @Override
    public boolean isValidConnection(BlockState state, BlockState neighbor) {
        if (neighbor.getBlock() instanceof CopyCubeResetFieldBlock) {
            return neighbor.getValue(FizzlerFieldBlock.AXIS) == state.getValue(FACING).getAxis()
                    && neighbor.getValue(FizzlerFieldBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(FizzlerFieldBlock.HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof CopyCubeResetEmitterBlock) {
            return neighbor.getValue(FACING) == state.getValue(FACING).getOpposite()
                    && neighbor.getValue(HALF) == state.getValue(HALF)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(ACTIVE);
        }

        return false;
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!world.isClientSide && entity instanceof CopyCubeBase && this.isInsideField(entity.getBoundingBox(), pos, state)) {
            CopyCubeBase copy = (CopyCubeBase)entity;
            if (IcePickConfig.ignoresCopyReset(copy)) {
                if (!copy.isFizzling()) copy.onTouchingFizzler();
            } else {
                copy.resetCopiedState();
            }
        }
    }


    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return this.hasTileEntity(state) ? TileEntityTypeInit.COPY_CUBE_RESET_EMITTER.get().create() : null;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader, List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_2"));
        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_3"));
        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_4"));
        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_5"));
        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_extra_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.copy_cube_reset_emitter_extra_2"));
    }
}
